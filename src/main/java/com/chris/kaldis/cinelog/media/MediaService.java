package com.chris.kaldis.cinelog.media;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Service
public class MediaService {

    private final MediaItemRepository mediaItems;
    private final GenreRepository genres;
    private final ViewingRepository viewings;
    private final PersonRepository people;

    public MediaService(MediaItemRepository mediaItems, GenreRepository genres,
                        ViewingRepository viewings, PersonRepository people) {
        this.mediaItems = mediaItems;
        this.genres = genres;
        this.viewings = viewings;
        this.people = people;
    }

    @Transactional(readOnly = true)
    public List<Viewing> viewingsForYear(int year) {
        return viewings.findByWatchedOnBetweenOrderByWatchedOnAsc(
                LocalDate.of(year, 1, 1),
                LocalDate.of(year, 12, 31));
    }

    @Transactional(readOnly = true)
    public List<MediaItem> wishlist() {
        return mediaItems.findByWishlistedTrueOrderByTitleAsc();
    }

    @Transactional
    public MediaItem addToWishlist(WishlistMovie input) {
        MediaItem item = findExistingMovie(input)
                .orElseGet(() -> newMovie(input));

        replaceMovieDetails(item, input);
        item.setWishlisted(true);
        return saveMovie(item);
    }

    @Transactional
    public void removeFromWishlist(Long id) {
        MediaItem item = mediaItems.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Wishlist movie not found"));
        if (!item.isWishlisted()) {
            throw new IllegalArgumentException("Movie is not in the wishlist");
        }
        item.setWishlisted(false);
        if (!viewings.existsByMediaItemId(item.getId())) {
            mediaItems.delete(item);
        }
    }

    @Transactional(readOnly = true)
    public Viewing getViewing(Long id) {
        return viewings.findWithDetailsById(id)
                .orElseThrow(() -> new IllegalArgumentException("Viewing not found"));
    }

    @Transactional
    public Viewing logViewing(LogViewing input) {
        MediaItem item = findExistingMovie(input)
                .orElseGet(() -> newMovie(input));

        replaceMovieDetails(item, input);
        item.setWishlisted(false);

        Viewing viewing = new Viewing(input.watchedOn(), input.inCinema(), input.comments());
        item.addViewing(viewing);

        // Cascade saves the viewing when the movie is saved.
        saveMovie(item);
        return viewing;
    }

    @Transactional
    public Viewing updateViewing(Long id, LogViewing input) {
        Viewing viewing = getViewing(id);
        MediaItem item = viewing.getMediaItem();

        validateTmdbIdForUpdate(item, input.tmdbId());
        replaceMovieDetails(item, input);
        item.setWishlisted(false);
        updateViewingDetails(viewing, input);
        saveMovie(item);
        return viewing;
    }

    private void validateTmdbIdForUpdate(MediaItem item, Integer tmdbId) {
        if (tmdbId == null) {
            return;
        }

        Optional<MediaItem> existing = mediaItems.findByTmdbId(tmdbId);
        if (existing.isPresent()
                && !Objects.equals(existing.get().getId(), item.getId())) {
            throw new IllegalArgumentException("This TMDB movie is already logged");
        }
    }

    private void replaceMovieDetails(MediaItem item, MediaItemInput input) {
        item.getDirectors().clear();
        applyDetails(item, input);
        item.getGenres().clear();
        item.getGenres().addAll(resolveGenres(input.genres()));
        item.setTitle(input.title());
    }

    private void updateViewingDetails(Viewing viewing, LogViewing input) {
        viewing.setWatchedOn(input.watchedOn());
        viewing.setInCinema(input.inCinema());
        viewing.setComments(input.comments());
    }

    private MediaItem saveMovie(MediaItem item) {
        try {
            return mediaItems.saveAndFlush(item);
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException(
                    "Unable to save movie because its metadata conflicts with an existing record", e);
        }
    }

    @Transactional
    public void deleteViewing(Long id) {
        Viewing viewing = getViewing(id);
        MediaItem item = viewing.getMediaItem();
        viewings.delete(viewing);
        // Drop the media item once its last viewing is gone, so orphan movies don't pile up.
        if (!viewings.existsByMediaItemId(item.getId()) && !item.isWishlisted()) {
            mediaItems.delete(item);
        }
    }

    private Set<Genre> resolveGenres(Set<String> names) {
        Set<Genre> resolved = new HashSet<>();
        if (names == null) {
            return resolved;
        }
        for (String name : names) {
            if (name == null || name.isBlank()) {
                continue;
            }
            resolved.add(genres.findByNameIgnoreCase(name)
                    .orElseGet(() -> genres.save(new Genre(name))));
        }
        return resolved;
    }

    private Optional<MediaItem> findExistingMovie(MediaItemInput input) {
        if (input.tmdbId() != null) {
            Optional<MediaItem> tmdbMatch = mediaItems.findByTmdbId(input.tmdbId());
            if (tmdbMatch.isPresent()) {
                return tmdbMatch;
            }
        }
        if (input.releaseYear() == null) {
            // No release year: reuse the existing item only when the title matches exactly one
            // movie, otherwise we risk attaching the viewing to the wrong film.
            List<MediaItem> matches = mediaItems.findByTitleIgnoreCase(input.title());
            return matches.size() == 1
                    ? Optional.of(matches.getFirst())
                    : Optional.empty();
        }
        return mediaItems.findByTitleIgnoreCaseAndReleaseYear(input.title(), input.releaseYear());
    }

    private MediaItem newMovie(MediaItemInput input) {
        MediaItem item = new MediaItem(input.title());
        item.setMediaType(MediaType.MOVIE);
        return item;
    }

    // Single place that maps movie metadata onto a media item.
    private void applyDetails(MediaItem item, MediaItemInput input) {
        item.getDirectors().addAll(resolvePeople(input.directors()));
        item.setReleaseYear(input.releaseYear());
        item.setRuntimeMinutes(input.runtimeMinutes());
        item.setTmdbId(input.tmdbId());
        item.setPosterPath(input.posterPath());
    }

    private Set<Person> resolvePeople(List<String> names) {
        Set<Person> resolved = new HashSet<>();
        if (names == null) {
            return resolved;
        }
        for (String name : names) {
            if (name == null || name.isBlank()) {
                continue;
            }
            String trimmedName = name.trim();
            resolved.add(people.findByNameIgnoreCase(trimmedName)
                    .orElseGet(() -> people.save(new Person(trimmedName))));
        }
        return resolved;
    }

}
