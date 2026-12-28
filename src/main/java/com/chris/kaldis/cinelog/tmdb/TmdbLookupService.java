package com.chris.kaldis.cinelog.tmdb;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TmdbLookupService {

    private final TmdbClient client;

    public TmdbLookupService(TmdbClient client) {
        this.client = client;
    }

    /** Up to {@code limit} matches; each match costs one extra details request. */
    public List<MovieLookup> findMatches(String title, Integer year, int limit) {
        return client.searchMovies(title, year).stream()
                .filter(Objects::nonNull)
                .limit(limit)
                .map(result -> client.movieDetails(result.id()))
                .filter(Objects::nonNull)
                .map(this::toLookup)
                .toList();
    }

    private MovieLookup toLookup(TmdbClient.MovieDetails d) {
        return new MovieLookup(d.id(), d.title(), parseYear(d.releaseDate()), findDirectors(d.credits()),
                d.runtime(), parseGenres(d.genres()), d.posterPath());
    }

    private Integer parseYear(String releaseDate) {
        if (releaseDate == null || releaseDate.length() < 4) {
            return null;
        }
        String year = releaseDate.substring(0, 4);
        if (!year.chars().allMatch(Character::isDigit)) {
            return null;
        }
        return Integer.parseInt(year);
    }

    private List<String> findDirectors(TmdbClient.Credits credits) {
        if (credits == null || credits.crew() == null) {
            return List.of();
        }
        return credits.crew().stream()
                .filter(Objects::nonNull)
                .filter(c -> "Director".equals(c.job()))
                .map(TmdbClient.CrewMember::name)
                .filter(Objects::nonNull)
                .toList();
    }

    private Set<String> parseGenres(List<TmdbClient.Genre> genres) {
        if (genres == null) {
            return Set.of();
        }
        return genres.stream()
                .filter(Objects::nonNull)
                .map(TmdbClient.Genre::name)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }
}