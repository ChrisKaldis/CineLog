package com.chris.kaldis.cinelog.media;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MediaItemRepository extends JpaRepository<MediaItem, Long> {

    Optional<MediaItem> findByTitleIgnoreCaseAndReleaseYear(String title, Integer releaseYear);

    List<MediaItem> findByTitleIgnoreCase(String title);

    boolean existsByTmdbId(Integer tmdbId);

    Optional<MediaItem> findByTmdbId(Integer tmdbId);
}