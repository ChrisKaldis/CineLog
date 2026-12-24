package com.chris.kaldis.cinelog.tmdb;

/** Builds full image URLs from TMDB poster paths. */
public final class TmdbImages {

    private static final String BASE_URL = "https://image.tmdb.org/t/p/";

    private TmdbImages() {
    }

    /** Returns null when the movie has no poster. */
    public static String posterUrl(String posterPath, String size) {
        if (posterPath == null || posterPath.isBlank()) {
            return null;
        }
        return BASE_URL + size + posterPath;
    }
}
