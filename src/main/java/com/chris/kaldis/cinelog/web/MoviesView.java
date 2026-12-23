package com.chris.kaldis.cinelog.web;

import com.chris.kaldis.cinelog.media.Genre;
import com.chris.kaldis.cinelog.media.LogViewing;
import com.chris.kaldis.cinelog.media.MediaService;
import com.chris.kaldis.cinelog.media.Viewing;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Route("")
@PageTitle("CineLog")
public class MoviesView extends VerticalLayout {

    private final MediaService service;

    private final IntegerField yearFilter = new IntegerField("Year");
    private final Grid<Viewing> grid = new Grid<>(Viewing.class, false);

    private final TextField titleField = new TextField("Title");
    private final IntegerField releaseYearField = new IntegerField("Release year");
    private final TextField directorField = new TextField("Director");
    private final IntegerField runtimeField = new IntegerField("Runtime (minutes)");
    private final TextField genresField = new TextField("Genres (comma separated)");
    private final DatePicker watchedOnField = new DatePicker("Watched on");
    private final Checkbox inCinemaField = new Checkbox("Seen in cinema");
    private final TextArea commentsField = new TextArea("Comments");

    public MoviesView(MediaService service) {
        this.service = service;

        setSizeFull();

        yearFilter.setValue(LocalDate.now().getYear());
        yearFilter.setStepButtonsVisible(true);
        yearFilter.addValueChangeListener(e -> refresh());

        configureGrid();

        titleField.setRequiredIndicatorVisible(true);
        watchedOnField.setValue(LocalDate.now());
        commentsField.setWidth("100%");

        Button save = new Button("Save", e -> save());
        save.addThemeNames("primary");

        FormLayout form = new FormLayout(
                titleField, releaseYearField, directorField, runtimeField,
                genresField, watchedOnField, inCinemaField, commentsField);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 2));

        add(new H2("CineLog"),
                new HorizontalLayout(yearFilter),
                grid,
                new H2("Log a movie"),
                form,
                save);

        refresh();
    }

    private void configureGrid() {
        grid.addColumn(Viewing::getWatchedOn).setHeader("Watched on").setAutoWidth(true);
        grid.addColumn(v -> v.getMediaItem().getTitle()).setHeader("Title").setAutoWidth(true);
        grid.addColumn(v -> v.getMediaItem().getReleaseYear()).setHeader("Year").setAutoWidth(true);
        grid.addColumn(v -> v.getMediaItem().getDirector()).setHeader("Director").setAutoWidth(true);
        grid.addColumn(v -> v.getMediaItem().getRuntimeMinutes()).setHeader("Minutes").setAutoWidth(true);
        grid.addColumn(v -> v.getMediaItem().getGenres().stream()
                        .map(Genre::getName)
                        .sorted()
                        .collect(Collectors.joining(", ")))
                .setHeader("Genres").setAutoWidth(true);
        grid.addColumn(v -> v.isInCinema() ? "Yes" : "No").setHeader("Cinema").setAutoWidth(true);
        grid.addColumn(Viewing::getComments).setHeader("Comments").setFlexGrow(1);
        grid.setSizeFull();
    }

    private void refresh() {
        Integer year = yearFilter.getValue();
        if (year == null) {
            grid.setItems();
            return;
        }
        grid.setItems(service.viewingsForYear(year));
    }

    private void save() {
        String title = titleField.getValue().trim();
        if (title.isEmpty() || watchedOnField.isEmpty()) {
            Notification.show("Title and watched date are required");
            return;
        }

        service.logViewing(new LogViewing(
                title,
                releaseYearField.getValue(),
                directorField.getValue(),
                runtimeField.getValue(),
                parseGenres(genresField.getValue()),
                watchedOnField.getValue(),
                inCinemaField.getValue(),
                commentsField.getValue()));

        Notification.show("Saved");
        clearForm();
        refresh();
    }

    private Set<String> parseGenres(String text) {
        if (text == null || text.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(text.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    private void clearForm() {
        titleField.clear();
        releaseYearField.clear();
        directorField.clear();
        runtimeField.clear();
        genresField.clear();
        inCinemaField.clear();
        commentsField.clear();
        watchedOnField.setValue(LocalDate.now());
    }
}