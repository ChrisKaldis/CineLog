package com.chris.kaldis.cinelog.media;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MediaServiceTests {

    private MediaItemRepository mediaItems;
    private GenreRepository genres;
    private ViewingRepository viewings;
    private PersonRepository people;
    private MediaService service;

    @BeforeEach
    void setUp() {
        mediaItems = mock(MediaItemRepository.class);
        genres = mock(GenreRepository.class);
        viewings = mock(ViewingRepository.class);
        people = mock(PersonRepository.class);
        service = new MediaService(mediaItems, genres, viewings, people);
    }

    @Test
    void logViewingCreatesMovieViewingGenresAndDirectors() {
        LogViewing input = new LogViewing(
                "Test Movie", 2024, List.of("Alice", "Bob"), 123,
                Set.of("Drama"), LocalDate.of(2024, 4, 5), true, "Great", 42, "/poster.jpg");

        when(mediaItems.findByTmdbId(42)).thenReturn(Optional.empty());
        when(mediaItems.saveAndFlush(any(MediaItem.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(genres.findByNameIgnoreCase("Drama")).thenReturn(Optional.empty());
        when(genres.save(any(Genre.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(people.findByNameIgnoreCase(anyString())).thenReturn(Optional.empty());
        when(people.save(any(Person.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Viewing result = service.logViewing(input);

        assertEquals(LocalDate.of(2024, 4, 5), result.getWatchedOn());
        assertTrue(result.isInCinema());
        assertSame(result, result.getMediaItem().getViewings().iterator().next());
        assertEquals("Test Movie", result.getMediaItem().getTitle());
        assertEquals(42, result.getMediaItem().getTmdbId());
        assertEquals(Set.of("Drama"), result.getMediaItem().getGenres().stream()
                .map(Genre::getName).collect(java.util.stream.Collectors.toSet()));
        verify(mediaItems).saveAndFlush(result.getMediaItem());
    }

    @Test
    void logViewingReusesExistingTmdbMovieAndBackfillsPoster() {
        MediaItem existing = new MediaItem("Existing");
        LogViewing input = new LogViewing(
                "Different title", 2024, List.of(), 100, Set.of(),
                LocalDate.of(2024, 1, 1), false, null, 42, "/poster.jpg");

        when(mediaItems.findByTmdbId(42)).thenReturn(Optional.of(existing));
        when(mediaItems.saveAndFlush(existing)).thenReturn(existing);

        Viewing result = service.logViewing(input);

        assertSame(existing, result.getMediaItem());
        assertEquals("/poster.jpg", existing.getPosterPath());
        verify(mediaItems, never()).findByTitleIgnoreCaseAndReleaseYear(anyString(), anyInt());
    }

    @Test
    void logViewingFallsBackToTitleAndYearWhenTmdbIdIsUnknown() {
        MediaItem existing = new MediaItem("Existing");
        existing.setId(1L);
        LogViewing input = new LogViewing(
                "Existing", 2024, List.of(), 100, Set.of(),
                LocalDate.of(2024, 1, 1), false, null, 42, "/poster.jpg");

        when(mediaItems.findByTmdbId(42)).thenReturn(Optional.empty());
        when(mediaItems.findByTitleIgnoreCaseAndReleaseYear("Existing", 2024))
                .thenReturn(List.of(existing));
        when(mediaItems.saveAndFlush(existing)).thenReturn(existing);

        Viewing result = service.logViewing(input);

        assertSame(existing, result.getMediaItem());
        assertEquals(42, existing.getTmdbId());
        assertEquals("/poster.jpg", existing.getPosterPath());
    }

    @Test
    void reportsNoExistingMatch() {
        MovieMatchResult result = service.matchMovie(wishlistMovie("Missing", 2024, null));

        assertInstanceOf(MovieMatchResult.NotFound.class, result);
    }

    @Test
    void reportsExactlyOneTitleAndYearMatch() {
        MediaItem existing = new MediaItem("Existing");
        existing.setReleaseYear(2024);
        when(mediaItems.findByTitleIgnoreCaseAndReleaseYear("Existing", 2024))
                .thenReturn(List.of(existing));

        MovieMatchResult result = service.matchMovie(wishlistMovie("Existing", 2024, null));

        assertInstanceOf(MovieMatchResult.Found.class, result);
        assertSame(existing, ((MovieMatchResult.Found) result).movie());
    }

    @Test
    void reportsMultipleTitleAndYearMatchesAsAmbiguous() {
        List<MediaItem> candidates = List.of(new MediaItem("Same"), new MediaItem("Same"));
        when(mediaItems.findByTitleIgnoreCaseAndReleaseYear("Same", 2024)).thenReturn(candidates);

        MovieMatchResult result = service.matchMovie(wishlistMovie("Same", 2024, null));

        assertInstanceOf(MovieMatchResult.Ambiguous.class, result);
        assertEquals(candidates, ((MovieMatchResult.Ambiguous) result).candidates());
    }

    @Test
    void reusesOneTitleMatchWhenReleaseYearIsUnavailable() {
        MediaItem existing = new MediaItem("Existing");
        when(mediaItems.findByTitleIgnoreCase("Existing")).thenReturn(List.of(existing));

        MovieMatchResult result = service.matchMovie(wishlistMovie("Existing", null, null));

        assertInstanceOf(MovieMatchResult.Found.class, result);
        assertSame(existing, ((MovieMatchResult.Found) result).movie());
    }

    @Test
    void reportsMultipleTitleMatchesWithoutReleaseYearAsAmbiguous() {
        List<MediaItem> candidates = List.of(new MediaItem("Same"), new MediaItem("Same"));
        when(mediaItems.findByTitleIgnoreCase("Same")).thenReturn(candidates);

        MovieMatchResult result = service.matchMovie(wishlistMovie("Same", null, null));

        assertInstanceOf(MovieMatchResult.Ambiguous.class, result);
        assertEquals(candidates, ((MovieMatchResult.Ambiguous) result).candidates());
    }

    @Test
    void exactTmdbIdMatchTakesPrecedenceOverTitle() {
        MediaItem tmdbMatch = new MediaItem("TMDB movie");
        when(mediaItems.findByTmdbId(42)).thenReturn(Optional.of(tmdbMatch));

        MovieMatchResult result = service.matchMovie(wishlistMovie("Different title", 1900, 42));

        assertInstanceOf(MovieMatchResult.Found.class, result);
        assertSame(tmdbMatch, ((MovieMatchResult.Found) result).movie());
        verify(mediaItems, never()).findByTitleIgnoreCaseAndReleaseYear(anyString(), anyInt());
    }

    @Test
    void unknownTmdbIdCanBackfillAnExistingManualEntry() {
        MediaItem manual = new MediaItem("Manual");
        manual.setId(5L);
        when(mediaItems.findByTmdbId(42)).thenReturn(Optional.empty());
        when(mediaItems.findByTitleIgnoreCaseAndReleaseYear("Manual", 2024))
                .thenReturn(List.of(manual));
        when(mediaItems.saveAndFlush(manual)).thenReturn(manual);

        MediaItem result = service.addToWishlist(wishlistMovie("Manual", 2024, 42));

        assertSame(manual, result);
        assertEquals(42, manual.getTmdbId());
    }

    @Test
    void conflictingTmdbIdDoesNotReuseOrOverwriteExistingMovie() {
        MediaItem existing = new MediaItem("Same title");
        existing.setId(1L);
        existing.setTmdbId(10);
        when(mediaItems.findByTmdbId(42)).thenReturn(Optional.empty());
        when(mediaItems.findByTitleIgnoreCaseAndReleaseYear("Same title", 2024))
                .thenReturn(List.of(existing));
        when(mediaItems.saveAndFlush(any(MediaItem.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MediaItem result = service.addToWishlist(wishlistMovie("Same title", 2024, 42));

        assertNotSame(existing, result);
        assertEquals(10, existing.getTmdbId());
        assertEquals(42, result.getTmdbId());
    }

    @Test
    void missingInputTmdbIdDoesNotClearExistingIdentity() {
        MediaItem existing = new MediaItem("Same title");
        existing.setTmdbId(10);
        when(mediaItems.findByTitleIgnoreCaseAndReleaseYear("Same title", 2024))
                .thenReturn(List.of(existing));
        when(mediaItems.saveAndFlush(existing)).thenReturn(existing);

        service.addToWishlist(wishlistMovie("Same title", 2024, null));

        assertEquals(10, existing.getTmdbId());
    }

    @Test
    void ambiguousWishlistDoesNotSaveOrMutateCandidates() {
        MediaItem first = new MediaItem("Same");
        MediaItem second = new MediaItem("Same");
        when(mediaItems.findByTitleIgnoreCaseAndReleaseYear("Same", 2024))
                .thenReturn(List.of(first, second));

        AmbiguousMovieMatchException error = assertThrows(
                AmbiguousMovieMatchException.class,
                () -> service.addToWishlist(wishlistMovie("Same", 2024, null)));

        assertEquals(List.of(first, second), error.getCandidates());
        assertFalse(first.isWishlisted());
        assertFalse(second.isWishlisted());
        verify(mediaItems, never()).saveAndFlush(any(MediaItem.class));
        verify(genres, never()).save(any(Genre.class));
        verify(people, never()).save(any(Person.class));
    }

    @Test
    void ambiguousViewingDoesNotCreateViewingOrSaveMovie() {
        MediaItem first = new MediaItem("Same");
        MediaItem second = new MediaItem("Same");
        when(mediaItems.findByTitleIgnoreCaseAndReleaseYear("Same", 2024))
                .thenReturn(List.of(first, second));

        assertThrows(AmbiguousMovieMatchException.class,
                () -> service.logViewing(logViewing("Same", 2024, null)));

        assertTrue(first.getViewings().isEmpty());
        assertTrue(second.getViewings().isEmpty());
        verify(mediaItems, never()).saveAndFlush(any(MediaItem.class));
        verify(viewings, never()).save(any(Viewing.class));
        verify(genres, never()).save(any(Genre.class));
        verify(people, never()).save(any(Person.class));
    }

    @Test
    void selectedCandidateContinuesAmbiguousWishlistOperation() {
        MediaItem selected = new MediaItem("Same");
        selected.setId(10L);
        MediaItem other = new MediaItem("Same");
        other.setId(11L);
        when(mediaItems.findByTitleIgnoreCaseAndReleaseYear("Same", 2024))
                .thenReturn(List.of(selected, other));
        when(mediaItems.saveAndFlush(selected)).thenReturn(selected);

        MediaItem result = service.addToWishlist(wishlistMovie("Same", 2024, null), 10L);

        assertSame(selected, result);
        assertTrue(selected.isWishlisted());
        assertFalse(other.isWishlisted());
    }

    @Test
    void selectedCandidateContinuesAmbiguousViewingOperation() {
        MediaItem selected = new MediaItem("Same");
        selected.setId(10L);
        MediaItem other = new MediaItem("Same");
        other.setId(11L);
        when(mediaItems.findByTitleIgnoreCaseAndReleaseYear("Same", 2024))
                .thenReturn(List.of(selected, other));
        when(mediaItems.saveAndFlush(selected)).thenReturn(selected);

        Viewing result = service.logViewing(logViewing("Same", 2024, null), 10L);

        assertSame(selected, result.getMediaItem());
        assertEquals(1, selected.getViewings().size());
        assertTrue(other.getViewings().isEmpty());
    }

    private WishlistMovie wishlistMovie(String title, Integer year, Integer tmdbId) {
        return new WishlistMovie(title, year, List.of(), null, Set.of(), tmdbId, null);
    }

    private LogViewing logViewing(String title, Integer year, Integer tmdbId) {
        return new LogViewing(title, year, List.of(), null, Set.of(),
                LocalDate.of(2024, 1, 1), false, null, tmdbId, null);
    }

    @Test
    void removeFromWishlistDeletesItemWhenItHasNoViewings() {
        MediaItem item = new MediaItem("Old");
        item.setId(7L);
        item.setWishlisted(true);
        when(mediaItems.findById(7L)).thenReturn(Optional.of(item));
        when(viewings.existsByMediaItemId(7L)).thenReturn(false);

        service.removeFromWishlist(7L);

        assertFalse(item.isWishlisted());
        verify(mediaItems).delete(item);
    }

    @Test
    void removeFromWishlistRejectsMovieThatIsNotWishlisted() {
        MediaItem item = new MediaItem("Logged movie");
        item.setId(8L);
        item.setWishlisted(false);
        when(mediaItems.findById(8L)).thenReturn(Optional.of(item));

        assertThrows(IllegalArgumentException.class, () -> service.removeFromWishlist(8L));
        verify(viewings, never()).existsByMediaItemId(any());
        verify(mediaItems, never()).delete(any(MediaItem.class));
    }

    @Test
    void updateViewingRejectsTmdbIdAlreadyUsedByAnotherMovie() {
        MediaItem original = new MediaItem("Original");
        original.setId(1L);
        Viewing viewing = new Viewing(LocalDate.of(2024, 1, 1), false, null);
        viewing.setId(10L);
        viewing.setMediaItem(original);

        MediaItem duplicate = new MediaItem("Duplicate");
        duplicate.setId(2L);
        LogViewing input = new LogViewing(
                "Updated", 2024, List.of(), 90, Set.of(),
                LocalDate.of(2024, 2, 2), true, null, 99, null);

        when(viewings.findWithDetailsById(10L)).thenReturn(Optional.of(viewing));
        when(mediaItems.findByTmdbId(99)).thenReturn(Optional.of(duplicate));

        assertThrows(IllegalArgumentException.class, () -> service.updateViewing(10L, input));
    }

    @Test
    void updateViewingUpdatesMovieAndViewingDetails() {
        MediaItem original = new MediaItem("Original");
        original.setId(1L);
        original.setTmdbId(99);
        Viewing viewing = new Viewing(LocalDate.of(2024, 1, 1), false, null);
        viewing.setId(10L);
        viewing.setMediaItem(original);

        LogViewing input = new LogViewing(
                "Updated", 2024, List.of("Director"), 90, Set.of("Drama"),
                LocalDate.of(2024, 2, 2), true, "Updated comments", 99, "/poster.jpg");

        when(viewings.findWithDetailsById(10L)).thenReturn(Optional.of(viewing));
        when(mediaItems.findByTmdbId(99)).thenReturn(Optional.of(original));
        when(genres.findByNameIgnoreCase("Drama")).thenReturn(Optional.empty());
        when(genres.save(any(Genre.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(people.findByNameIgnoreCase("Director")).thenReturn(Optional.empty());
        when(people.save(any(Person.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Viewing result = service.updateViewing(10L, input);

        assertSame(viewing, result);
        assertEquals("Updated", original.getTitle());
        assertEquals(2024, original.getReleaseYear());
        assertEquals(90, original.getRuntimeMinutes());
        assertEquals(99, original.getTmdbId());
        assertEquals("/poster.jpg", original.getPosterPath());
        assertFalse(original.isWishlisted());
        assertEquals(LocalDate.of(2024, 2, 2), viewing.getWatchedOn());
        assertTrue(viewing.isInCinema());
        assertEquals("Updated comments", viewing.getComments());
        verify(mediaItems).saveAndFlush(original);
    }

    @Test
    void updateViewingTranslatesDatabaseTmdbUniquenessFailure() {
        MediaItem original = new MediaItem("Original");
        original.setId(1L);
        Viewing viewing = new Viewing(LocalDate.of(2024, 1, 1), false, null);
        viewing.setId(10L);
        viewing.setMediaItem(original);
        LogViewing input = new LogViewing(
                "Updated", 2024, List.of(), 90, Set.of(),
                LocalDate.of(2024, 2, 2), true, null, 99, null);

        when(viewings.findWithDetailsById(10L)).thenReturn(Optional.of(viewing));
        when(mediaItems.findByTmdbId(99)).thenReturn(Optional.empty());
        when(mediaItems.saveAndFlush(original))
                .thenThrow(new DataIntegrityViolationException("unique tmdb_id"));

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class, () -> service.updateViewing(10L, input));

        assertTrue(exception.getMessage().contains("conflicts"));
    }

    @Test
    void deleteViewingDeletesLastOrphanMovie() {
        MediaItem item = new MediaItem("Only Viewing");
        item.setId(3L);
        Viewing viewing = new Viewing(LocalDate.of(2024, 1, 1), false, null);
        viewing.setId(11L);
        item.addViewing(viewing);

        when(viewings.findWithDetailsById(11L)).thenReturn(Optional.of(viewing));
        when(viewings.existsByMediaItemId(3L)).thenReturn(false);

        service.deleteViewing(11L);

        verify(viewings).delete(viewing);
        verify(mediaItems).delete(item);
    }

    @Test
    void viewingsDelegatesToNewestFirstQuery() {
        List<Viewing> expected = List.of();
        when(viewings.findAllByOrderByWatchedOnDesc()).thenReturn(expected);

        assertSame(expected, service.viewings());
    }

    @Test
    void viewingYearsAreDistinctAndNewestFirst() {
        when(viewings.findDistinctWatchedOnDates()).thenReturn(List.of(
                LocalDate.of(2023, 1, 1),
                LocalDate.of(2024, 6, 1),
                LocalDate.of(2023, 12, 1)));

        assertEquals(List.of(2024, 2023), service.viewingYears());
    }

    @Test
    void viewingsForYearDelegatesToDateRange() {
        List<Viewing> expected = List.of();
        when(viewings.findByWatchedOnBetweenOrderByWatchedOnDesc(
                LocalDate.of(2023, 1, 1), LocalDate.of(2023, 12, 31))).thenReturn(expected);

        assertSame(expected, service.viewingsForYear(2023));
    }
}
