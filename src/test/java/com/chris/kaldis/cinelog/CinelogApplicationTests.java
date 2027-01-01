package com.chris.kaldis.cinelog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class CinelogApplicationTests extends PostgresIntegrationSupport {

	@Value("${local.server.port}")
	private int port;

	private final HttpClient httpClient = HttpClient.newHttpClient();

	@Test
	void contextLoads() {
	}

	@Test
	void healthEndpointsExposeOnlyAggregateStatus() throws IOException, InterruptedException {
		for (String path : new String[] {
				"/actuator/health",
				"/actuator/health/liveness",
				"/actuator/health/readiness"
		}) {
			HttpResponse<String> response = get(path);

			assertEquals(200, response.statusCode(), path);
			assertTrue(response.body().contains("\"status\":\"UP\""), path);
			assertFalse(response.body().contains("components"), path);
			assertFalse(response.body().contains("details"), path);
		}
	}

	@Test
	void sensitiveActuatorEndpointsAreNotExposed() throws IOException, InterruptedException {
		for (String[] endpoint : new String[][] {
				{"/actuator/env", "propertySources"},
				{"/actuator/beans", "\"contexts\""},
				{"/actuator/configprops", "\"contexts\""}
		}) {
			HttpResponse<String> response = get(endpoint[0]);

			assertFalse(response.body().contains(endpoint[1]), endpoint[0]);
		}
	}

	private HttpResponse<String> get(String path) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create("http://localhost:" + port + path))
				.GET()
				.build();
		return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
	}

}
