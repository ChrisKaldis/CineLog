package com.chris.kaldis.cinelog.media;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ViewingRepository extends JpaRepository<Viewing, Long> {

    // Fetches media item and genres in the same query to avoid N+1 lazy loads in the UI.
    @EntityGraph(attributePaths = {"mediaItem", "mediaItem.genres", "mediaItem.directors"})
    Optional<Viewing> findWithDetailsById(Long id);

    boolean existsByMediaItemId(Long mediaItemId);

    @Query("select distinct v.watchedOn from Viewing v")
    List<LocalDate> findDistinctWatchedOnDates();

    @EntityGraph(attributePaths = {"mediaItem", "mediaItem.genres", "mediaItem.directors"})
    List<Viewing> findAllByOrderByWatchedOnDesc();

    @EntityGraph(attributePaths = {"mediaItem", "mediaItem.genres", "mediaItem.directors"})
    List<Viewing> findByWatchedOnBetweenOrderByWatchedOnDesc(LocalDate start, LocalDate end);
}
