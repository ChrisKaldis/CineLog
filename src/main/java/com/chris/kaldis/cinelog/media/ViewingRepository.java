package com.chris.kaldis.cinelog.media;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ViewingRepository extends JpaRepository<Viewing, Long> {

    @EntityGraph(attributePaths = {"mediaItem", "mediaItem.genres"})
    List<Viewing> findByWatchedOnBetweenOrderByWatchedOnAsc(LocalDate start, LocalDate end);
}