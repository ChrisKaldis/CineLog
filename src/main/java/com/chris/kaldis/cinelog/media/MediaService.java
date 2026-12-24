package com.chris.kaldis.cinelog.media;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class MediaService {

    private final MediaItemRepository mediaItems;
    private final GenreRepository genres;
    private final ViewingRepository viewings;

    public MediaService(MediaItemRepository mediaItems, GenreRepository genres, ViewingRepository viewings) {
        this.mediaItems = mediaItems;
        this.genres = genres;
        this.viewings = viewings;
    }

    @Transactional(readOnly = true)
    public List<Viewing> viewingsForYear(int year) {
        return viewings.findByWatchedOnBetweenOrderByWatchedOnAsc(
                LocalDate.of(year, 1, 1),
                LocalDate.of(year, 12, 31));
    }

    @Transactional(readOnly = true)
    public Viewing getViewing(Long id) {
        return requireViewing(id);
    }

    @Transactional
    public Viewing logViewing(LogViewing input) {
        MediaItem item = findExistingMovie(input)
                .orElseGet(() -> newMovie(input));

        // Backfill the poster when the movie already exists without one
        if (item.getPosterPath() == null && input.posterPath() != null) {
            item.setPosterPath(input.posterPath());
        }

        for (String name : input.genres()) {
            Genre genre = genres.findByName(name)
                    .orElseGet(() -> genres.save(new Genre(name)));
            item.getGenres().add(genre);
        }

        Viewing viewing = new Viewing(input.watchedOn(), input.inCinema(), input.comments());
        item.addViewing(viewing);

        // Cascade saves the viewing when the movie is saved
        mediaItems.save(item);
        return viewing;
    }

    @Transactional
    public Viewing updateViewing(Long id, LogViewing input) {
        Viewing viewing = requireViewing(id);
        MediaItem item = viewing.getMediaItem();

        if (input.tmdbId() != null) {
            mediaItems.findByTmdbId(input.tmdbId())
                    .filter(other -> !other.getId().equals(item.getId()))
                    .ifPresent(other -> {
                        throw new IllegalArgumentException("This TMDB movie is already logged");
                    });
        }

        item.setTitle(input.title());
        item.setDirector(input.director());
        item.setReleaseYear(input.releaseYear());
        item.setRuntimeMinutes(input.runtimeMinutes());
        item.setTmdbId(input.tmdbId());
        item.setPosterPath(input.posterPath());

        item.getGenres().clear();
        for (String name : input.genres()) {
            Genre genre = genres.findByName(name)
                    .orElseGet(() -> genres.save(new Genre(name)));
            item.getGenres().add(genre);
        }

        viewing.setWatchedOn(input.watchedOn());
        viewing.setInCinema(input.inCinema());
        viewing.setComments(input.comments());
        return viewing;
    }

    @Transactional
    public void deleteViewing(Long id) {
        viewings.delete(requireViewing(id));
    }

    private Viewing requireViewing(Long id) {
        return viewings.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Viewing not found"));
    }

    private Optional<MediaItem> findExistingMovie(LogViewing input) {
        if (input.tmdbId() != null) {
            return mediaItems.findByTmdbId(input.tmdbId());
        }
        if (input.releaseYear() == null) {
            return Optional.empty();
        }
        return mediaItems.findByTitleIgnoreCaseAndReleaseYear(input.title(), input.releaseYear());
    }

    private MediaItem newMovie(LogViewing input) {
        MediaItem item = new MediaItem(input.title());
        item.setMediaType(MediaType.MOVIE);
        item.setDirector(input.director());
        item.setReleaseYear(input.releaseYear());
        item.setRuntimeMinutes(input.runtimeMinutes());
        item.setTmdbId(input.tmdbId());
        item.setPosterPath(input.posterPath());
        return item;
    }
}
