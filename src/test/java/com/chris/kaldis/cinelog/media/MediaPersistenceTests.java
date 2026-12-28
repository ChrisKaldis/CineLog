package com.chris.kaldis.cinelog.media;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class MediaPersistenceTests {

    @Autowired
    private MediaService mediaService;

    @Autowired
    private MediaItemRepository mediaItems;

    @Autowired
    private ViewingRepository viewings;

    @Autowired
    private PersonRepository people;

    @Autowired
    private GenreRepository genres;

    @Test
    void logsViewingAndPersistsItThroughTheService() {
        String title = "Persistence Test " + UUID.randomUUID();
        int tmdbId = 900000000 + (int) (System.nanoTime() % 1_000_000);
        LogViewing input = new LogViewing(
                title, 2024, List.of("Test Director"), 110, Set.of("Drama"),
                LocalDate.of(2024, 6, 15), true, "Persisted viewing", tmdbId, "/test.jpg");

        Viewing viewing = mediaService.logViewing(input);

        assertNotNull(viewing.getId());
        assertNotNull(viewing.getMediaItem().getId());
        assertTrue(mediaItems.findByTmdbId(tmdbId).isPresent());
        assertTrue(viewings.existsByMediaItemId(viewing.getMediaItem().getId()));
    }

    @Test
    void wishlistAndViewingShareTheSameMovieRecord() {
        String title = "Wishlist Test " + UUID.randomUUID();
        int tmdbId = 910000000 + (int) (System.nanoTime() % 1_000_000);

        MediaItem wished = mediaService.addToWishlist(new WishlistMovie(
                title, 2024, List.of("Test Director"), 95, Set.of("Comedy"), tmdbId, "/wish.jpg"));

        Viewing viewing = mediaService.logViewing(new LogViewing(
                title, 2024, List.of("Test Director"), 95, Set.of("Comedy"),
                LocalDate.of(2024, 7, 1), false, null, tmdbId, "/wish.jpg"));

        assertEquals(wished.getId(), viewing.getMediaItem().getId());
        assertFalse(viewing.getMediaItem().isWishlisted());
    }

    @Test
    void ambiguousWishlistDoesNotCreateOrChangeDatabaseRecords() {
        String title = "Ambiguous Wishlist " + UUID.randomUUID();
        MediaItem first = manualMovie(title, 2024);
        MediaItem second = manualMovie(title, 2024);
        mediaItems.saveAllAndFlush(List.of(first, second));
        long movieCount = mediaItems.count();
        long viewingCount = viewings.count();

        assertThrows(AmbiguousMovieMatchException.class,
                () -> mediaService.addToWishlist(new WishlistMovie(
                        title, 2024, List.of(), null, Set.of(), null, null)));

        assertEquals(movieCount, mediaItems.count());
        assertEquals(viewingCount, viewings.count());
        assertFalse(mediaItems.findById(first.getId()).orElseThrow().isWishlisted());
        assertFalse(mediaItems.findById(second.getId()).orElseThrow().isWishlisted());
    }

    @Test
    void ambiguousViewingDoesNotCreateMovieOrViewingRecords() {
        String title = "Ambiguous Viewing " + UUID.randomUUID();
        MediaItem first = manualMovie(title, 2024);
        MediaItem second = manualMovie(title, 2024);
        mediaItems.saveAllAndFlush(List.of(first, second));
        long movieCount = mediaItems.count();
        long viewingCount = viewings.count();

        assertThrows(AmbiguousMovieMatchException.class,
                () -> mediaService.logViewing(new LogViewing(
                        title, 2024, List.of(), null, Set.of(),
                        LocalDate.of(2024, 8, 1), false, null, null, null)));

        assertEquals(movieCount, mediaItems.count());
        assertEquals(viewingCount, viewings.count());
        assertTrue(first.getViewings().isEmpty());
        assertTrue(second.getViewings().isEmpty());
    }

    @Test
    void personNamesAreUniqueRegardlessOfCase() {
        String name = "Case Person " + UUID.randomUUID();
        people.saveAndFlush(new Person(name));

        assertThrows(DataIntegrityViolationException.class,
                () -> people.saveAndFlush(new Person(name.toUpperCase(Locale.ROOT))));
    }

    @Test
    void genreNamesAreUniqueRegardlessOfCase() {
        String name = "Case Genre " + UUID.randomUUID();
        genres.saveAndFlush(new Genre(name));

        assertThrows(DataIntegrityViolationException.class,
                () -> genres.saveAndFlush(new Genre(name.toUpperCase(Locale.ROOT))));
    }

    private MediaItem manualMovie(String title, int releaseYear) {
        MediaItem movie = new MediaItem(title);
        movie.setReleaseYear(releaseYear);
        return movie;
    }
}
