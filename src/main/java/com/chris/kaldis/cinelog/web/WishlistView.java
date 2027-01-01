package com.chris.kaldis.cinelog.web;

import com.chris.kaldis.cinelog.media.MediaItem;
import com.chris.kaldis.cinelog.media.AmbiguousMovieMatchException;
import com.chris.kaldis.cinelog.media.MediaService;
import com.chris.kaldis.cinelog.media.WishlistMovie;
import com.chris.kaldis.cinelog.tmdb.MovieLookup;
import com.chris.kaldis.cinelog.tmdb.TmdbLookupService;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.springframework.beans.factory.annotation.Qualifier;

import java.util.List;
import java.util.concurrent.ExecutorService;

@Route("wishlist")
@PageTitle("CineLog - Wishlist")
public class WishlistView extends MainLayout {

    private final MediaService service;
    private final TmdbSearchRunner searchRunner;

    private final TextField searchField = new TextField("Movie title");
    private final MoviePosterGrid<MediaItem> posters;
    private final TmdbSearchStatus searchStatus = new TmdbSearchStatus();
    private final Button searchButton = UiComponents.button("Search TMDB", VaadinIcon.SEARCH);

    public WishlistView(MediaService service, TmdbLookupService lookupService,
                        @Qualifier("cinelogExecutor") ExecutorService executor) {
        super();
        this.service = service;
        this.searchRunner = new TmdbSearchRunner(lookupService, executor);
        this.posters = new MoviePosterGrid<>(item -> item, this::showDetails);
        this.posters.setEmptyState(VaadinIcon.BOOKMARK,
                "Your wishlist is empty. Search TMDB to add a movie.");

        searchField.setPlaceholder("Search TMDB");
        searchField.setWidth("320px");
        searchField.setManualValidation(true);
        searchField.setRequiredIndicatorVisible(true);
        searchField.addValueChangeListener(e -> {
            searchRunner.cancel();
            searchButton.setEnabled(true);
            searchField.setInvalid(false);
            searchField.setErrorMessage(null);
            searchStatus.clear();
        });
        searchField.addKeyPressListener(Key.ENTER, e -> search());
        searchButton.addThemeNames("primary");
        searchButton.addClickListener(e -> search());
        HorizontalLayout searchRow = new HorizontalLayout(searchField, new FormAction("TMDB", searchButton));
        searchRow.addClassName("movie-search-row");
        searchRow.setAlignItems(FlexComponent.Alignment.END);

        addContent(new H2("My wishlist"), searchRow, searchStatus);
        addAndExpandContent(posters);
        addDetachListener(event -> searchRunner.cancel());
        refresh();
    }

    private void showDetails(MediaItem item) {
        MovieDetailsDialog dialog = new MovieDetailsDialog(item, null);
        Button remove = UiComponents.button("Remove", VaadinIcon.TRASH);
        remove.addThemeNames("error");
        remove.addClickListener(e -> {
            dialog.close();
            confirmRemove(item);
        });
        Button close = UiComponents.button("Close", VaadinIcon.CLOSE);
        close.addThemeNames("tertiary");
        close.addClickListener(e -> dialog.close());
        dialog.getFooter().add(remove, close);
        dialog.open();
    }

    private void search() {
        if (!searchButton.isEnabled()) {
            return;
        }
        String title = searchField.getValue().trim();
        if (title.isEmpty()) {
            searchRunner.cancel();
            searchButton.setEnabled(true);
            searchField.setInvalid(true);
            searchField.setErrorMessage("Enter a movie title.");
            searchStatus.clear();
            return;
        }

        searchField.setInvalid(false);
        searchField.setErrorMessage(null);
        searchButton.setEnabled(false);
        searchStatus.loading("Searching TMDB...");
        searchRunner.search(title, null, matches -> {
            searchButton.setEnabled(true);
            if (matches.isEmpty()) {
                searchStatus.info("No TMDB matches found. Try another title.");
                return;
            }
            searchStatus.clear();
            showMatches(matches);
        }, message -> {
            searchButton.setEnabled(true);
            searchStatus.error(message, this::search);
        });
    }

    private void showMatches(List<MovieLookup> matches) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Add to wishlist");
        dialog.setWidth("640px");
        dialog.addClassName("movie-lookup-dialog");

        MovieLookupOptions options = new MovieLookupOptions(matches, "Add to wishlist", VaadinIcon.PLUS,
                movie -> addToWishlist(movie, dialog));
        dialog.add(options);
        dialog.getFooter().add(new Button("Cancel", UiComponents.icon(VaadinIcon.CLOSE),
                e -> dialog.close()));
        dialog.open();
    }

    private void addToWishlist(MovieLookup movie, Dialog dialog) {
        WishlistMovie input = new WishlistMovie(
                movie.title(),
                movie.releaseYear(),
                movie.directors(),
                movie.runtimeMinutes(),
                movie.genres(),
                movie.tmdbId(),
                movie.posterPath());
        try {
            finishAddingToWishlist(input, movie.title(), dialog, null, false);
        } catch (AmbiguousMovieMatchException e) {
            dialog.close();
            MovieMatchDialog matchDialog = new MovieMatchDialog(
                    e.getCandidates(),
                    candidate -> finishAddingToWishlist(
                            input, movie.title(), dialog, candidate.getId(), false),
                    () -> finishAddingToWishlist(input, movie.title(), dialog, null, true));
            matchDialog.open();
        }
    }

    private void finishAddingToWishlist(WishlistMovie input, String title, Dialog searchDialog,
                                        Long selectedMovieId, boolean createSeparate) {
        try {
            if (createSeparate) {
                service.addToWishlistAsNew(input);
            } else if (selectedMovieId != null) {
                service.addToWishlist(input, selectedMovieId);
            } else {
                service.addToWishlist(input);
            }
            searchDialog.close();
            refresh();
            Notification.show(title + " added to wishlist");
        } catch (IllegalArgumentException e) {
            Notification.show(e.getMessage() != null ? e.getMessage() : "Unable to add to wishlist");
        }
    }

    private void confirmRemove(MediaItem item) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Remove from wishlist?");
        dialog.setText("Remove " + item.getTitle() + " from your wishlist?");
        dialog.setCancelable(true);
        dialog.setConfirmText("Remove");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(e -> {
            service.removeFromWishlist(item.getId());
            refresh();
            Notification.show("Removed from wishlist");
        });
        dialog.open();
    }

    private void refresh() {
        posters.showLoading("Loading wishlist...");
        try {
            posters.setItems(service.wishlist());
        } catch (RuntimeException e) {
            posters.showError("Unable to load your wishlist. Please try again.", this::refresh);
        }
    }
}
