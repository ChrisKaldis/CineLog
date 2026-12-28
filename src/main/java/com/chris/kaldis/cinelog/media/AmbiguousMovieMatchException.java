package com.chris.kaldis.cinelog.media;

import lombok.Getter;

import java.util.List;

@Getter
public class AmbiguousMovieMatchException extends RuntimeException {

    private final List<MediaItem> candidates;

    public AmbiguousMovieMatchException(List<MediaItem> candidates) {
        super("Multiple movies match this title and release year");
        this.candidates = List.copyOf(candidates);
    }

}
