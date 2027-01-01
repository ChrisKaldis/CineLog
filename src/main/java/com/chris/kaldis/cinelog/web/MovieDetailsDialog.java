package com.chris.kaldis.cinelog.web;

import com.chris.kaldis.cinelog.media.Genre;
import com.chris.kaldis.cinelog.media.MediaItem;
import com.chris.kaldis.cinelog.media.Viewing;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

/** Details shown after a movie poster is selected. */
public class MovieDetailsDialog extends Dialog {

    public MovieDetailsDialog(MediaItem movie, Viewing viewing) {
        setHeaderTitle(movie.getTitle());
        setWidth("560px");
        addClassName("movie-details-dialog");

        VerticalLayout details = new VerticalLayout();
        details.setPadding(false);
        details.setSpacing(false);
        details.addClassName("movie-details");

        if (viewing != null) {
            addDetail(details, "Watched on", String.valueOf(viewing.getWatchedOn()));
            addDetail(details, "Seen in cinema", viewing.isInCinema() ? "Yes" : "No");
        }
        addDetail(details, "Release year", value(movie.getReleaseYear()));
        addDetail(details, "Directors", value(movie.directorNames()));
        addDetail(details, "Runtime", movie.getRuntimeMinutes() == null || movie.getRuntimeMinutes() <= 0
                ? "Not provided" : movie.getRuntimeMinutes() + " minutes");
        addDetail(details, "Genres", value(Genre.displayNames(movie.getGenres())));
        if (viewing != null) {
            addDetail(details, "Comments", comments(viewing));
        }

        add(details);
    }

    private void addDetail(VerticalLayout details, String label, String value) {
        Span labelSpan = new Span(label);
        labelSpan.addClassName("movie-detail-label");
        Span valueSpan = new Span(value);
        valueSpan.addClassName("movie-detail-value");
        Div row = new Div(labelSpan, valueSpan);
        row.addClassName("movie-detail-row");
        details.add(row);
    }

    private String value(Object value) {
        return value == null || value.toString().isBlank() ? "Not provided" : value.toString();
    }

    private String comments(Viewing viewing) {
        String comments = viewing.getComments();
        return comments == null || comments.isBlank() ? "None" : comments;
    }
}
