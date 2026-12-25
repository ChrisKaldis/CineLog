package com.chris.kaldis.cinelog.tmdb;

import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TmdbLookupService {

    private final TmdbClient client;

    public TmdbLookupService(TmdbClient client) {
        this.client = client;
    }

    /** Returns the top search match, with full details, or empty if nothing matched. */
    public Optional<MovieLookup> findBestMatch(String title, Integer year) {
        return client.searchMovies(title, year).stream()
                .findFirst()
                .map(first -> client.movieDetails(first.id()))
                .map(this::toLookup);
    }

    public List<MovieLookup> findMatches(String title, Integer year, int limit) {
        return client.searchMovies(title, year).stream()
                .limit(limit)
                .map(result -> client.movieDetails(result.id()))
                .map(this::toLookup)
                .toList();
    }

    private MovieLookup toLookup(TmdbClient.MovieDetails d) {
        Integer year = null;
        if (d.releaseDate() != null && d.releaseDate().length() >= 4) {
            year = Integer.parseInt(d.releaseDate().substring(0, 4));
        }

        String director = null;
        if (d.credits() != null && d.credits().crew() != null) {
            director = d.credits().crew().stream()
                    .filter(c -> "Director".equals(c.job()))
                    .map(TmdbClient.CrewMember::name)
                    .findFirst()
                    .orElse(null);
        }

        Set<String> genres = d.genres() == null ? Collections.emptySet() : d.genres().stream()
                .map(TmdbClient.Genre::name)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        return new MovieLookup(d.id(), d.title(), year, director, d.runtime(), genres, d.posterPath());
    }
}