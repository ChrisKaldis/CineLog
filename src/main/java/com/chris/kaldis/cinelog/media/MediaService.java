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

    @Transactional
    public Viewing logViewing(LogViewing input) {
        MediaItem item = findExistingMovie(input)
                .orElseGet(() -> newMovie(input));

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

    private Optional<MediaItem> findExistingMovie(LogViewing input) {
        if (input.releaseYear() != null) {
            return mediaItems.findByTitleIgnoreCaseAndReleaseYear(input.title(), input.releaseYear());
        }
        // No release year: reuse the existing item only when the title matches exactly one
        // movie, otherwise we risk attaching the viewing to the wrong film.
        List<MediaItem> matches = mediaItems.findByTitleIgnoreCase(input.title());
        return matches.size() == 1
                ? Optional.of(matches.get(0))
                : Optional.empty();
    }

    private MediaItem newMovie(LogViewing input) {
        MediaItem item = new MediaItem(input.title());
        item.setMediaType(MediaType.MOVIE);
        item.setDirector(input.director());
        item.setReleaseYear(input.releaseYear());
        item.setRuntimeMinutes(input.runtimeMinutes());
        return item;
    }
}