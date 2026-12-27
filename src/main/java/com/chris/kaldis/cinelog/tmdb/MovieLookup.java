package com.chris.kaldis.cinelog.tmdb;

import java.util.List;
import java.util.Set;

public record MovieLookup(
        Integer tmdbId,
        String title,
        Integer releaseYear,
        List<String> directors,
        Integer runtimeMinutes,
        Set<String> genres,
        String posterPath
) {}