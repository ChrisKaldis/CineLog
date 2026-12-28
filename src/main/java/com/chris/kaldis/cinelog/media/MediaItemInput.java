package com.chris.kaldis.cinelog.media;

import java.util.Set;

/** Movie metadata shared by viewing and wishlist inputs. */
public interface MediaItemInput {

    String title();

    Integer releaseYear();

    String director();

    Integer runtimeMinutes();

    Set<String> genres();

    Integer tmdbId();

    String posterPath();
}
