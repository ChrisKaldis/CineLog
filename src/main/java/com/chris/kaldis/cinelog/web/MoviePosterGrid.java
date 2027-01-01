package com.chris.kaldis.cinelog.web;

import com.chris.kaldis.cinelog.media.MediaItem;
import com.chris.kaldis.cinelog.tmdb.TmdbImages;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;

import java.util.Collection;
import java.util.function.Consumer;
import java.util.function.Function;

/** A poster-only browser whose items open details when clicked. */
public class MoviePosterGrid<T> extends FlexLayout {

    private final Function<T, MediaItem> movieExtractor;
    private final Consumer<T> selectionHandler;
    private VaadinIcon emptyIcon = VaadinIcon.FILM;
    private String emptyMessage = "No movies to show.";

    public MoviePosterGrid(Function<T, MediaItem> movieExtractor, Consumer<T> selectionHandler) {
        this.movieExtractor = movieExtractor;
        this.selectionHandler = selectionHandler;
        setFlexWrap(FlexLayout.FlexWrap.WRAP);
        setAlignContent(FlexLayout.ContentAlignment.START);
        setAlignItems(FlexComponent.Alignment.START);
        setJustifyContentMode(FlexComponent.JustifyContentMode.START);
        setSizeFull();
        addClassName("movie-poster-grid");
    }

    public void setEmptyState(VaadinIcon icon, String message) {
        emptyIcon = icon;
        emptyMessage = message;
    }

    public void showLoading(String message) {
        removeAll();
        add(UiComponents.loading(message));
    }

    public void showError(String message, Runnable retryHandler) {
        removeAll();
        add(UiComponents.error(message, retryHandler));
    }

    public void setItems(Collection<T> items) {
        removeAll();
        if (items.isEmpty()) {
            add(UiComponents.state(emptyIcon, emptyMessage));
            return;
        }
        for (T item : items) {
            add(createPoster(item));
        }
    }

    private NativeButton createPoster(T item) {
        MediaItem movie = movieExtractor.apply(item);
        NativeButton poster = new NativeButton();
        poster.setType(NativeButton.Type.BUTTON);
        poster.addClassName("movie-poster");
        poster.setAriaLabel("View details for " + caption(movie));
        poster.getElement().setAttribute("aria-haspopup", "dialog");

        Div artwork = new Div();
        artwork.addClassName("movie-poster-artwork");
        String url = TmdbImages.posterUrl(movie.getPosterPath(), "w342");
        if (url == null) {
            Span placeholder = new Span("No poster");
            placeholder.addClassName("movie-poster-placeholder");
            artwork.add(placeholder);
        } else {
            Image image = new Image(url, movie.getTitle() + " poster");
            image.addClassName("movie-poster-image");
            image.getElement().setAttribute("loading", "lazy");
            image.getElement().setAttribute("decoding", "async");
            artwork.add(image);
        }

        Span caption = new Span(caption(movie));
        caption.addClassName("movie-poster-caption");
        poster.add(artwork, caption);
        poster.addClickListener(event -> selectionHandler.accept(item));
        return poster;
    }

    private String caption(MediaItem movie) {
        return movie.getReleaseYear() == null
                ? movie.getTitle()
                : movie.getTitle() + " (" + movie.getReleaseYear() + ")";
    }
}
