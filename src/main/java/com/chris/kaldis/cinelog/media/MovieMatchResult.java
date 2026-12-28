package com.chris.kaldis.cinelog.media;

import java.util.List;

public sealed interface MovieMatchResult {

    record Found(MediaItem movie) implements MovieMatchResult {
    }

    record NotFound() implements MovieMatchResult {
    }

    record Ambiguous(List<MediaItem> candidates) implements MovieMatchResult {
        public Ambiguous {
            candidates = List.copyOf(candidates);
        }
    }
}
