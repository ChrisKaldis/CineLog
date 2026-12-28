package com.chris.kaldis.cinelog.web;

import com.chris.kaldis.cinelog.media.MediaItem;
import com.chris.kaldis.cinelog.tmdb.TmdbImages;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;

import java.util.Collection;
import java.util.function.Consumer;
import java.util.function.Function;

/** A poster-only browser whose items open details when clicked. */
public class MoviePosterGrid<T> extends FlexLayout {

    private final Function<T, MediaItem> movieExtractor;
    private final Consumer<T> selectionHandler;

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

    public void setItems(Collection<T> items) {
        removeAll();
        for (T item : items) {
            add(createPoster(item));
        }
    }

    private Div createPoster(T item) {
        MediaItem movie = movieExtractor.apply(item);
        Div poster = new Div();
        poster.addClassName("movie-poster");
        poster.getElement().setAttribute("role", "button");
        poster.getElement().setAttribute("tabindex", "0");
        poster.getElement().setAttribute("aria-label", "View details for " + caption(movie));

        String url = TmdbImages.posterUrl(movie.getPosterPath(), "w500");
        if (url == null) {
            Span placeholder = new Span("No poster");
            placeholder.addClassName("movie-poster-placeholder");
            poster.add(placeholder);
        } else {
            Image image = new Image(url, movie.getTitle());
            image.addClassName("movie-poster-image");
            poster.add(image);
        }

        Span caption = new Span(caption(movie));
        caption.addClassName("movie-poster-caption");
        poster.add(caption);
        poster.addClickListener(event -> selectionHandler.accept(item));
        poster.getElement().addEventListener("keydown", event -> {
            if (event.getEventData() == null) {
                return;
            }
            var key = event.getEventData().get("key");
            if (key != null && ("Enter".equals(key.asString()) || " ".equals(key.asString()))) {
                selectionHandler.accept(item);
            }
        });
        return poster;
    }

    private String caption(MediaItem movie) {
        return movie.getReleaseYear() == null
                ? movie.getTitle()
                : movie.getTitle() + " (" + movie.getReleaseYear() + ")";
    }
}
