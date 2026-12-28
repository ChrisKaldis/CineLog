package com.chris.kaldis.cinelog.media;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
                "Test Movie", 2024, "Alice, Bob", 123,
                Set.of("Drama"), LocalDate.of(2024, 4, 5), true, "Great", 42, "/poster.jpg");

        when(mediaItems.findByTmdbId(42)).thenReturn(Optional.empty());
        when(mediaItems.save(any(MediaItem.class))).thenAnswer(invocation -> invocation.getArgument(0));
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
        verify(mediaItems).save(result.getMediaItem());
    }

    @Test
    void logViewingReusesExistingTmdbMovieAndBackfillsPoster() {
        MediaItem existing = new MediaItem("Existing");
        LogViewing input = new LogViewing(
                "Different title", 2024, null, 100, Set.of(),
                LocalDate.of(2024, 1, 1), false, null, 42, "/poster.jpg");

        when(mediaItems.findByTmdbId(42)).thenReturn(Optional.of(existing));
        when(mediaItems.save(existing)).thenReturn(existing);

        Viewing result = service.logViewing(input);

        assertSame(existing, result.getMediaItem());
        assertEquals("/poster.jpg", existing.getPosterPath());
        verify(mediaItems, never()).findByTitleIgnoreCaseAndReleaseYear(anyString(), anyInt());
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
    void updateViewingRejectsTmdbIdAlreadyUsedByAnotherMovie() {
        MediaItem original = new MediaItem("Original");
        original.setId(1L);
        Viewing viewing = new Viewing(LocalDate.of(2024, 1, 1), false, null);
        viewing.setId(10L);
        viewing.setMediaItem(original);

        MediaItem duplicate = new MediaItem("Duplicate");
        duplicate.setId(2L);
        LogViewing input = new LogViewing(
                "Updated", 2024, null, 90, Set.of(),
                LocalDate.of(2024, 2, 2), true, null, 99, null);

        when(viewings.findWithDetailsById(10L)).thenReturn(Optional.of(viewing));
        when(mediaItems.findByTmdbId(99)).thenReturn(Optional.of(duplicate));

        assertThrows(IllegalArgumentException.class, () -> service.updateViewing(10L, input));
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
