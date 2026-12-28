package com.chris.kaldis.cinelog.tmdb;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TmdbClientTests {

    private HttpServer server;
    private final AtomicReference<MockResponse> response =
            new AtomicReference<>(new MockResponse(200, "{\"results\":[]}"));
    private final AtomicReference<String> authorization = new AtomicReference<>();
    private final AtomicInteger requestCount = new AtomicInteger();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            requestCount.incrementAndGet();
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            MockResponse mockResponse = response.get();
            if (mockResponse.delayMillis() > 0) {
                try {
                    Thread.sleep(mockResponse.delayMillis());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
            byte[] body = mockResponse.body().getBytes(StandardCharsets.UTF_8);
            try {
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(mockResponse.status(), body.length);
                exchange.getResponseBody().write(body);
            } catch (IOException ignored) {
                // A timed-out client may close the exchange before this mock sends its response.
            } finally {
                exchange.close();
            }
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void searchesSuccessfullyWithBearerToken() {
        response.set(new MockResponse(200,
                "{\"results\":[{\"id\":7,\"title\":\"Example\",\"release_date\":\"2024-01-02\"}]}"));

        var matches = client("test-token").searchMovies("Example", 2024);

        assertEquals(1, matches.size());
        assertEquals(7, matches.get(0).id());
        assertEquals("Bearer test-token", authorization.get());
    }

    @Test
    void retrievesMovieDetailsSuccessfully() {
        response.set(new MockResponse(200,
                "{\"id\":7,\"title\":\"Example\",\"release_date\":\"2024-01-02\","
                        + "\"runtime\":101,\"genres\":[{\"name\":\"Drama\"}],"
                        + "\"credits\":{\"crew\":[{\"name\":\"Director\",\"job\":\"Director\"}]},"
                        + "\"poster_path\":\"/poster.jpg\"}"));

        TmdbClient.MovieDetails details = client("test-token").movieDetails(7);

        assertEquals(7, details.id());
        assertEquals(101, details.runtime());
        assertEquals("Drama", details.genres().get(0).name());
        assertEquals("/poster.jpg", details.posterPath());
    }

    @Test
    void emptySearchIsAValidEmptyResult() {
        response.set(new MockResponse(200, "{\"results\":[]}"));

        assertTrue(client("test-token").searchMovies("No match", null).isEmpty());
    }

    @Test
    void timeoutIsReportedWithoutExposingTransportDetails() {
        response.set(new MockResponse(200, "{\"results\":[]}", 500));

        TmdbException exception = assertThrows(
                TmdbException.class, () -> client("test-token", 100).searchMovies("Slow", null));

        assertEquals("TMDB took too long to respond. Please try again.", exception.getMessage());
    }

    @Test
    void rejectsBothUnauthorizedAndForbiddenResponsesSafely() {
        for (int status : new int[]{401, 403}) {
            response.set(new MockResponse(status, "private response details"));

            TmdbException exception = assertThrows(
                    TmdbException.class, () -> client("test-token").searchMovies("Example", null));

            assertEquals(
                    "TMDB rejected the configured access token. Check that TMDB_ACCESS_TOKEN is valid.",
                    exception.getMessage());
            assertTrue(!exception.getMessage().contains("private"));
            assertTrue(!exception.getMessage().contains("test-token"));
        }
    }

    @Test
    void reportsRateLimiting() {
        response.set(new MockResponse(429, "private response details"));

        TmdbException exception = assertThrows(
                TmdbException.class, () -> client("test-token").searchMovies("Example", null));

        assertEquals("TMDB is receiving too many requests. Please try again shortly.", exception.getMessage());
        assertEquals(1, requestCount.get());
    }

    @Test
    void reportsServerFailuresAsTemporary() {
        response.set(new MockResponse(503, "private response details"));

        TmdbException exception = assertThrows(
                TmdbException.class, () -> client("test-token").searchMovies("Example", null));

        assertEquals("TMDB is temporarily unavailable. Please try again shortly.", exception.getMessage());
    }

    @Test
    void reportsUnexpectedResponseBodies() {
        response.set(new MockResponse(200, "not json"));

        TmdbException exception = assertThrows(
                TmdbException.class, () -> client("test-token").searchMovies("Example", null));

        assertEquals("TMDB returned an unexpected response. Please try again.", exception.getMessage());
    }

    @Test
    void reportsJsonWithoutTheExpectedSearchResults() {
        response.set(new MockResponse(200, "{}"));

        TmdbException exception = assertThrows(
                TmdbException.class, () -> client("test-token").searchMovies("Example", null));

        assertEquals("TMDB returned an unexpected response. Please try again.", exception.getMessage());
    }

    @Test
    void reportsDetailsWithoutRequiredFields() {
        response.set(new MockResponse(200, "{\"id\":7}"));

        TmdbException exception = assertThrows(
                TmdbException.class, () -> client("test-token").movieDetails(7));

        assertEquals("TMDB returned an unexpected response. Please try again.", exception.getMessage());
    }

    @Test
    void missingCredentialsNeverSendARequest() {
        TmdbException exception = assertThrows(
                TmdbException.class, () -> client("  ").searchMovies("Example", null));

        assertEquals(
                "TMDB lookup is unavailable because TMDB_ACCESS_TOKEN is not configured.",
                exception.getMessage());
        assertEquals(0, requestCount.get());
    }

    private TmdbClient client(String token) {
        return client(token, 2_000);
    }

    private TmdbClient client(String token, int timeoutMillis) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(timeoutMillis);
        requestFactory.setReadTimeout(timeoutMillis);
        RestClient.Builder builder = RestClient.builder().requestFactory(requestFactory);
        return new TmdbClient(builder, token, "http://localhost:" + server.getAddress().getPort());
    }

    private record MockResponse(int status, String body, int delayMillis) {
        private MockResponse(int status, String body) {
            this(status, body, 0);
        }
    }
}
