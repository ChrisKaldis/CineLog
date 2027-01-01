package com.chris.kaldis.cinelog.web;

import com.chris.kaldis.cinelog.media.MediaItem;
import com.chris.kaldis.cinelog.tmdb.TmdbImages;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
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
        setWidth("640px");
        addClassName("movie-match-dialog");

        VerticalLayout options = new VerticalLayout();
        options.setPadding(false);
        options.addClassName("movie-match-options");
        for (MediaItem candidate : candidates) {
            options.add(candidateOption(candidate, onSelect));
        }

        add(options);
        getFooter().add(
                new Button("Create a separate movie", UiComponents.icon(VaadinIcon.PLUS), event -> {
                    close();
                    onCreateSeparate.run();
                }),
                new Button("Cancel", UiComponents.icon(VaadinIcon.CLOSE), event -> close()));
    }

    private HorizontalLayout candidateOption(MediaItem movie, Consumer<MediaItem> onSelect) {
        HorizontalLayout details = new HorizontalLayout();
        details.addClassName("movie-match-option");
        String posterUrl = TmdbImages.posterUrl(movie.getPosterPath(), "w185");
        if (posterUrl != null) {
            Image poster = new Image(posterUrl, movie.getTitle() + " poster");
            poster.setWidth("70px");
            poster.getElement().setAttribute("loading", "lazy");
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
        description.addClassName("movie-match-details");
        description.setPadding(false);
        description.setSpacing(false);
        Button select = new Button("Use this movie", UiComponents.icon(VaadinIcon.CHECK), event -> {
            close();
            onSelect.accept(movie);
        });
        select.addThemeNames("primary");
        details.add(description, select);
        details.setAlignItems(FlexComponent.Alignment.CENTER);
        details.setWidthFull();
        return details;
    }
}
