package com.chris.kaldis.cinelog.tmdb;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

@Component
public class TmdbClient {

    private final RestClient restClient;
    private final String accessToken;

    public TmdbClient(RestClient.Builder builder,
                      @Value("${tmdb.access-token:}") String accessToken,
                      @Value("${tmdb.base-url:https://api.themoviedb.org/3}") String baseUrl) {
        this.accessToken = accessToken == null ? "" : accessToken.trim();
        RestClient.Builder clientBuilder = builder.baseUrl(baseUrl);
        if (!this.accessToken.isEmpty()) {
            clientBuilder.defaultHeader("Authorization", "Bearer " + this.accessToken);
        }
        this.restClient = clientBuilder.build();
    }

    public List<SearchResult> searchMovies(String title, Integer year) {
        SearchResponse response = execute(() -> restClient.get()
                .uri(uri -> uri.path("/search/movie")
                        .queryParam("query", title)
                        .queryParamIfPresent("year", Optional.ofNullable(year))
                        .build())
                .retrieve()
                .body(SearchResponse.class));
        if (response == null || response.results() == null
                || response.results().stream().anyMatch(result ->
                        result == null || result.id() < 1 || result.title() == null)) {
            throw TmdbException.unexpectedResponse();
        }
        return response.results();
    }

    public MovieDetails movieDetails(int id) {
        MovieDetails details = execute(() -> restClient.get()
                .uri(uri -> uri.path("/movie/{id}")
                        .queryParam("append_to_response", "credits")
                        .build(id))
                .retrieve()
                .body(MovieDetails.class));
        if (details == null || details.id() != id || details.title() == null) {
            throw TmdbException.unexpectedResponse();
        }
        return details;
    }

    private <T> T execute(Supplier<T> request) {
        if (accessToken.isEmpty()) {
            throw TmdbException.missingCredentials();
        }
        try {
            return request.get();
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            if (status == 401 || status == 403) {
                throw TmdbException.invalidCredentials(e);
            }
            if (status == 429) {
                throw TmdbException.rateLimited(e);
            }
            if (status >= 500 && status < 600) {
                throw TmdbException.serviceUnavailable(e);
            }
            throw TmdbException.unexpectedResponse(e);
        } catch (ResourceAccessException e) {
            if (isTimeout(e)) {
                throw TmdbException.timedOut(e);
            }
            throw TmdbException.unavailable(e);
        } catch (RestClientException e) {
            throw TmdbException.unexpectedResponse(e);
        }
    }

    private boolean isTimeout(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException) {
                return true;
            }
        }
        return false;
    }

    // Jackson mapping records for TMDB responses, kept next to the client that uses them.
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SearchResponse(List<SearchResult> results) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SearchResult(int id, String title, @JsonProperty("release_date") String releaseDate) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MovieDetails(int id,
                               String title,
                               @JsonProperty("release_date") String releaseDate,
                               Integer runtime,
                               List<Genre> genres,
                               Credits credits,
                               @JsonProperty("poster_path") String posterPath) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Genre(String name) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Credits(List<CrewMember> crew) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CrewMember(String name, String job) {}
}