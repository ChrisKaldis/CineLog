package com.chris.kaldis.cinelog.media;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ViewingRepository extends JpaRepository<Viewing, Long> {

    @Override
    @EntityGraph(attributePaths = {"mediaItem", "mediaItem.genres"})
    Optional<Viewing> findById(Long id);

    @EntityGraph(attributePaths = {"mediaItem", "mediaItem.genres"})
    Optional<Viewing> findWithDetailsById(Long id);

    boolean existsByMediaItemId(Long mediaItemId);

    @EntityGraph(attributePaths = {"mediaItem", "mediaItem.genres"})
    List<Viewing> findByWatchedOnBetweenOrderByWatchedOnAsc(LocalDate start, LocalDate end);
}
