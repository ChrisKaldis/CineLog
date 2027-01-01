package com.chris.kaldis.cinelog.web;

import com.chris.kaldis.cinelog.tmdb.MovieLookup;
import com.chris.kaldis.cinelog.tmdb.TmdbImages;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

import java.util.List;
import java.util.function.Consumer;

/** Rich, selectable TMDB search results shared by the Add and Wishlist views. */
final class MovieLookupOptions extends VerticalLayout {

    MovieLookupOptions(List<MovieLookup> movies, String actionLabel, VaadinIcon actionIcon,
                       Consumer<MovieLookup> onSelect) {
        setPadding(false);
        setSpacing(false);
        addClassName("movie-lookup-options");
        for (MovieLookup movie : movies) {
            add(createOption(movie, actionLabel, actionIcon, onSelect));
        }
    }

    private NativeButton createOption(MovieLookup movie, String actionLabel, VaadinIcon actionIcon,
                                      Consumer<MovieLookup> onSelect) {
        String year = movie.releaseYear() == null ? "unknown year" : String.valueOf(movie.releaseYear());
        String directors = movie.directors() == null || movie.directors().isEmpty()
                ? "unknown director" : String.join(", ", movie.directors());

        NativeButton option = new NativeButton();
        option.setType(NativeButton.Type.BUTTON);
        option.addClassName("movie-lookup-option");
        option.setAriaLabel(actionLabel + ": " + movie.title() + " (" + year + "), " + directors);

        Span layout = new Span();
        layout.addClassName("movie-lookup-option-layout");
        layout.add(createArtwork(movie), createDetails(movie, year, directors),
                createAction(actionLabel, actionIcon));

        option.add(layout);
        option.addClickListener(event -> onSelect.accept(movie));
        return option;
    }

    private Span createArtwork(MovieLookup movie) {
        Span artwork = new Span();
        artwork.addClassName("movie-lookup-poster");
        String url = TmdbImages.posterUrl(movie.posterPath(), "w185");
        if (url == null) {
            Span placeholder = new Span("No poster");
            placeholder.addClassName("movie-lookup-no-poster");
            artwork.add(placeholder);
        } else {
            Image image = new Image(url, movie.title() + " poster");
            image.getElement().setAttribute("loading", "lazy");
            image.getElement().setAttribute("decoding", "async");
            artwork.add(image);
        }
        return artwork;
    }

    private Span createDetails(MovieLookup movie, String year, String directors) {
        Span details = new Span();
        details.addClassName("movie-lookup-details");

        Span title = new Span(movie.title());
        title.addClassName("movie-lookup-title");
        Span metadata = new Span(year + " · " + directors);
        metadata.addClassName("movie-lookup-meta");
        details.add(title, metadata);

        String runtime = movie.runtimeMinutes() == null || movie.runtimeMinutes() <= 0
                ? "" : movie.runtimeMinutes() + " min";
        String genres = movie.genres() == null || movie.genres().isEmpty()
                ? "" : String.join(", ", movie.genres().stream().sorted().toList());
        String extra = runtime + (runtime.isEmpty() || genres.isEmpty() ? "" : " · ") + genres;
        if (!extra.isEmpty()) {
            Span extraDetails = new Span(extra);
            extraDetails.addClassName("movie-lookup-extra");
            details.add(extraDetails);
        }
        return details;
    }

    private Span createAction(String actionLabel, VaadinIcon actionIcon) {
        Span action = new Span();
        action.addClassName("movie-lookup-action");
        action.add(UiComponents.icon(actionIcon), new Span(actionLabel));
        return action;
    }
}
