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
                .thenReturn(Optional.of(existing));
        when(mediaItems.saveAndFlush(existing)).thenReturn(existing);

        Viewing result = service.logViewing(input);

        assertSame(existing, result.getMediaItem());
        assertEquals(42, existing.getTmdbId());
        assertEquals("/poster.jpg", existing.getPosterPath());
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
    void viewingsForYearDelegatesToDateRange() {
        List<Viewing> expected = List.of();
        when(viewings.findByWatchedOnBetweenOrderByWatchedOnAsc(
                LocalDate.of(2023, 1, 1), LocalDate.of(2023, 12, 31))).thenReturn(expected);

        assertSame(expected, service.viewingsForYear(2023));
    }
}
