package com.chris.kaldis.cinelog.web;

import com.chris.kaldis.cinelog.media.MediaItem;
import com.chris.kaldis.cinelog.media.AmbiguousMovieMatchException;
import com.chris.kaldis.cinelog.media.MediaService;
import com.chris.kaldis.cinelog.media.WishlistMovie;
import com.chris.kaldis.cinelog.tmdb.MovieLookup;
import com.chris.kaldis.cinelog.tmdb.TmdbLookupService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Route("wishlist")
@PageTitle("CineLog - Wishlist")
public class WishlistView extends MainLayout {

    private final MediaService service;
    private final TmdbLookupService lookupService;

    private final TextField searchField = new TextField("Movie title");
    private final MoviePosterGrid<MediaItem> posters;

    public WishlistView(MediaService service, TmdbLookupService lookupService) {
        super();
        this.service = service;
        this.lookupService = lookupService;
        this.posters = new MoviePosterGrid<>(item -> item, this::showDetails);

        searchField.setPlaceholder("Search TMDB");
        searchField.setWidth("320px");
        Button search = new Button("Search TMDB", e -> search());
        search.addThemeNames("primary");
        HorizontalLayout searchRow = new HorizontalLayout(searchField, new FormAction("TMDB", search));
        searchRow.setAlignItems(FlexComponent.Alignment.END);

        addContent(new H2("My wishlist"), searchRow);
        addAndExpandContent(posters);
        refresh();
    }

    private void showDetails(MediaItem item) {
        MovieDetailsDialog dialog = new MovieDetailsDialog(item, null);
        Button remove = new Button("Remove", e -> {
            dialog.close();
            confirmRemove(item);
        });
        remove.addThemeNames("tertiary", "error");
        Button close = new Button("Close", e -> dialog.close());
        dialog.getFooter().add(remove, close);
        dialog.open();
    }

    private void search() {
        String title = searchField.getValue().trim();
        if (title.isEmpty()) {
            Notification.show("Enter a movie title");
            return;
        }

        List<MovieLookup> matches;
        try {
            matches = lookupService.findMatches(title, null, 5);
        } catch (RestClientException e) {
            Notification.show("TMDB lookup failed. Check TMDB_ACCESS_TOKEN and your connection.");
            return;
        }
        if (matches.isEmpty()) {
            Notification.show("No TMDB match found");
            return;
        }
        showMatches(matches);
    }

    private void showMatches(List<MovieLookup> matches) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Add to wishlist");

        VerticalLayout options = new VerticalLayout();
        for (MovieLookup movie : matches) {
            String year = movie.releaseYear() == null ? "unknown year" : String.valueOf(movie.releaseYear());
            String directors = movie.directors().isEmpty()
                    ? "unknown director" : String.join(", ", movie.directors());
            Button option = new Button("Add " + movie.title() + " (" + year + ") - " + directors,
                    e -> addToWishlist(movie, dialog));
            option.setWidthFull();
            options.add(option);
        }

        dialog.add(options);
        dialog.getFooter().add(new Button("Cancel", e -> dialog.close()));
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
        posters.setItems(service.wishlist());
    }
}
