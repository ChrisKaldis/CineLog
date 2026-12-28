package com.chris.kaldis.cinelog.media;

import java.util.Set;

public record WishlistMovie(
        String title,
        Integer releaseYear,
        String director,
        Integer runtimeMinutes,
        Set<String> genres,
        Integer tmdbId,
        String posterPath
) implements MediaItemInput {}
