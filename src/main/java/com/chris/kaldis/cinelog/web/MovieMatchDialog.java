package com.chris.kaldis.cinelog.web;

import com.chris.kaldis.cinelog.media.MediaItem;
import com.chris.kaldis.cinelog.tmdb.TmdbImages;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

import java.util.List;
import java.util.function.Consumer;

/** Lets the user resolve a title match before a viewing or wishlist entry is saved. */
public class MovieMatchDialog extends Dialog {

    public MovieMatchDialog(List<MediaItem> candidates, Consumer<MediaItem> onSelect,
                            Runnable onCreateSeparate) {
        setHeaderTitle("Choose the matching movie");
        setWidth("600px");

        VerticalLayout options = new VerticalLayout();
        options.setPadding(false);
        for (MediaItem candidate : candidates) {
            options.add(candidateOption(candidate, onSelect));
        }

        add(options);
        getFooter().add(
                new Button("Create a separate movie", event -> {
                    close();
                    onCreateSeparate.run();
                }),
                new Button("Cancel", event -> close()));
    }

    private HorizontalLayout candidateOption(MediaItem movie, Consumer<MediaItem> onSelect) {
        HorizontalLayout details = new HorizontalLayout();
        String posterUrl = TmdbImages.posterUrl(movie.getPosterPath(), "w185");
        if (posterUrl != null) {
            Image poster = new Image(posterUrl, movie.getTitle() + " poster");
            poster.setWidth("70px");
            details.add(poster);
        }

        String year = movie.getReleaseYear() == null
                ? "Unknown year" : String.valueOf(movie.getReleaseYear());
        String directors = movie.directorNames().isBlank()
                ? "Unknown director" : movie.directorNames();
        VerticalLayout description = new VerticalLayout(
                new Span(movie.getTitle()),
                new Span(year),
                new Span(directors));
        description.setPadding(false);
        description.setSpacing(false);
        Button select = new Button("Use this movie", event -> {
            close();
            onSelect.accept(movie);
        });
        details.add(description, select);
        details.setAlignItems(FlexComponent.Alignment.CENTER);
        details.setWidthFull();
        return details;
    }
}
