package com.chris.kaldis.cinelog.tmdb;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TmdbLookupServiceTests {

    @Test
    void findMatchesReturnsAllDirectors() {
        TmdbClient client = mock(TmdbClient.class);
        when(client.searchMovies("Example", 2024)).thenReturn(List.of(
                new TmdbClient.SearchResult(1, "Example", "2024-01-01")));
        when(client.movieDetails(1)).thenReturn(new TmdbClient.MovieDetails(
                1,
                "Example",
                "2024-01-01",
                120,
                List.of(),
                new TmdbClient.Credits(List.of(
                        new TmdbClient.CrewMember("First Director", "Director"),
                        new TmdbClient.CrewMember("Producer", "Producer"),
                        new TmdbClient.CrewMember("Second Director", "Director"))),
                null));

        TmdbLookupService service = new TmdbLookupService(client);

        List<MovieLookup> matches = service.findMatches("Example", 2024, 5);

        assertEquals(1, matches.size());
        assertEquals(List.of("First Director", "Second Director"), matches.get(0).directors());
    }

    @Test
    void findMatchesHonorsLimitAndSkipsMissingDetails() {
        TmdbClient client = mock(TmdbClient.class);
        when(client.searchMovies("Example", null)).thenReturn(List.of(
                new TmdbClient.SearchResult(1, "One", "2023-01-01"),
                new TmdbClient.SearchResult(2, "Two", "2022-02-02"),
                new TmdbClient.SearchResult(3, "Three", "2021-03-03")));
        when(client.movieDetails(1)).thenReturn(null);
        when(client.movieDetails(2)).thenReturn(new TmdbClient.MovieDetails(
                2, "Two", "2022-02-02", 95, null, null, null));

        TmdbLookupService service = new TmdbLookupService(client);

        List<MovieLookup> matches = service.findMatches("Example", null, 2);

        assertEquals(1, matches.size());
        assertEquals(2022, matches.get(0).releaseYear());
        assertEquals(List.of(), matches.get(0).directors());
        assertEquals(Set.of(), matches.get(0).genres());
        verify(client, never()).movieDetails(3);
    }
}
