package com.chris.kaldis.cinelog.tmdb;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;

@Component
public class TmdbClient {

    private final RestClient restClient;

    public TmdbClient(RestClient.Builder builder,
                      @Value("${tmdb.access-token}") String accessToken) {
        this.restClient = builder
                .baseUrl("https://api.themoviedb.org/3")
                .defaultHeader("Authorization", "Bearer " + accessToken)
                .build();
    }

    public List<SearchResult> searchMovies(String title, Integer year) {
        SearchResponse response = restClient.get()
                .uri(uri -> uri.path("/search/movie")
                        .queryParam("query", title)
                        .queryParamIfPresent("year", Optional.ofNullable(year))
                        .build())
                .retrieve()
                .body(SearchResponse.class);
        return response == null || response.results() == null ? List.of() : response.results();
    }

    public MovieDetails movieDetails(int id) {
        return restClient.get()
                .uri(uri -> uri.path("/movie/{id}")
                        .queryParam("append_to_response", "credits")
                        .build(id))
                .retrieve()
                .body(MovieDetails.class);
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