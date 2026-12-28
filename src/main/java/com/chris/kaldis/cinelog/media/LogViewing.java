package com.chris.kaldis.cinelog.media;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public record LogViewing(
        String title,
        Integer releaseYear,
        List<String> directors,
        Integer runtimeMinutes,
        Set<String> genres,
        LocalDate watchedOn,
        boolean inCinema,
        String comments,
        Integer tmdbId,
        String posterPath
) implements MediaItemInput {}