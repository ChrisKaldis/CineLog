package com.chris.kaldis.cinelog.media;

import java.time.LocalDate;
import java.util.Set;

public record LogViewing(
        String title,
        Integer releaseYear,
        String director,
        Integer runtimeMinutes,
        Set<String> genres,
        LocalDate watchedOn,
        boolean inCinema,
        String comments,
        Integer tmdbId,
        String posterPath
) {
    public LogViewing(
            String title,
            Integer releaseYear,
            String director,
            Integer runtimeMinutes,
            Set<String> genres,
            LocalDate watchedOn,
            boolean inCinema,
            String comments) {
        this(title, releaseYear, director, runtimeMinutes, genres, watchedOn, inCinema, comments, null, null);
    }
}