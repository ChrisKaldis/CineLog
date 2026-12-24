package com.chris.kaldis.cinelog.tmdb;

import java.util.Set;

public record MovieLookup(
        Integer tmdbId,
        String title,
        Integer releaseYear,
        String director,
        Integer runtimeMinutes,
        Set<String> genres,
        String posterPath
) {}