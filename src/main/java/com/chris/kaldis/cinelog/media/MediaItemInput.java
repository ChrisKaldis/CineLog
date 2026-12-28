package com.chris.kaldis.cinelog.media;

import java.util.List;
import java.util.Set;

/** Movie metadata shared by viewing and wishlist inputs. */
public interface MediaItemInput {

    String title();

    Integer releaseYear();

    List<String> directors();

    Integer runtimeMinutes();

    Set<String> genres();

    Integer tmdbId();

    String posterPath();
}
