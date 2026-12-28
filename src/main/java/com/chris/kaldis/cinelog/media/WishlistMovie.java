package com.chris.kaldis.cinelog.media;

import java.util.List;
import java.util.Set;

public record WishlistMovie(
        String title,
        Integer releaseYear,
        List<String> directors,
        Integer runtimeMinutes,
        Set<String> genres,
        Integer tmdbId,
        String posterPath
) implements MediaItemInput {}
