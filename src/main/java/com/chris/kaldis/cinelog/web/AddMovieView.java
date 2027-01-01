package com.chris.kaldis.cinelog.web;

import com.chris.kaldis.cinelog.media.Genre;
import com.chris.kaldis.cinelog.media.AmbiguousMovieMatchException;
import com.chris.kaldis.cinelog.media.LogViewing;
import com.chris.kaldis.cinelog.media.MediaItem;
import com.chris.kaldis.cinelog.media.MediaService;
import com.chris.kaldis.cinelog.media.Viewing;
import com.chris.kaldis.cinelog.tmdb.MovieLookup;
import com.chris.kaldis.cinelog.tmdb.TmdbImages;
import com.chris.kaldis.cinelog.tmdb.TmdbLookupService;
import com.vaadin.flow.component.HasValidation;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.BeforeLeaveEvent;
import com.vaadin.flow.router.BeforeLeaveObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import org.springframework.beans.factory.annotation.Qualifier;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.stream.Collectors;

@Route("add")
@RouteAlias("edit/:viewingId")
@PageTitle("CineLog - Add movie")
public class AddMovieView extends MainLayout implements BeforeEnterObserver, BeforeLeaveObserver {

    // Transparent 1x1 gif so the preview always has a valid src before a poster is chosen.
    private static final String BLANK_POSTER =
            "data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7";

    private final MediaService service;
    private final TmdbSearchRunner lookupRunner;

    private Long viewingId;
    private Integer tmdbId;
    private String posterPath;
    private boolean formDirty;
    private boolean saving;

    private final H2 heading = new H2("Log a movie");
    private final TextField titleField = new TextField("Title");
    private final IntegerField releaseYearField = new IntegerField("Release year");
    private final TextField directorField = new TextField("Directors (comma separated)");
    private final IntegerField runtimeField = new IntegerField("Runtime (minutes)");
    private final TextField genresField = new TextField("Genres (comma separated)");
    private final DatePicker watchedOnField = new DatePicker("Watched on");
    private final Checkbox inCinemaField = new Checkbox("Seen in cinema");
    private final TextArea commentsField = new TextArea("Comments");
    private final Image posterPreview = new Image(BLANK_POSTER, "Movie poster");
    private final TmdbSearchStatus lookupStatus = new TmdbSearchStatus();
    private final Button save = UiComponents.button("Save", VaadinIcon.CHECK);
    private final Button cancelButton = UiComponents.button("Cancel", VaadinIcon.CLOSE);
    private final Button lookupButton = UiComponents.button("Look up on TMDB", VaadinIcon.SEARCH);

    public AddMovieView(MediaService service, TmdbLookupService lookupService,
                        @Qualifier("cinelogExecutor") ExecutorService executor) {
        super();
        this.service = service;
        this.lookupRunner = new TmdbSearchRunner(lookupService, executor);

        titleField.setManualValidation(true);
        watchedOnField.setManualValidation(true);
        releaseYearField.setManualValidation(true);
        runtimeField.setManualValidation(true);
        titleField.setRequiredIndicatorVisible(true);
        watchedOnField.setRequiredIndicatorVisible(true);
        titleField.addValueChangeListener(e -> {
            formDirty = true;
            lookupRunner.cancel();
            lookupButton.setEnabled(true);
            clearError(titleField);
            lookupStatus.clear();
        });
        titleField.addKeyPressListener(Key.ENTER, e -> lookup());
        watchedOnField.addValueChangeListener(e -> {
            formDirty = true;
            clearError(watchedOnField);
        });
        releaseYearField.addValueChangeListener(e -> {
            formDirty = true;
            lookupRunner.cancel();
            lookupButton.setEnabled(true);
            clearError(releaseYearField);
            lookupStatus.clear();
        });
        runtimeField.addValueChangeListener(e -> {
            formDirty = true;
            clearError(runtimeField);
        });
        directorField.addValueChangeListener(e -> formDirty = true);
        genresField.addValueChangeListener(e -> formDirty = true);
        inCinemaField.addValueChangeListener(e -> formDirty = true);
        commentsField.addValueChangeListener(e -> formDirty = true);
        watchedOnField.setValue(LocalDate.now());
        commentsField.setWidth("100%");

        posterPreview.setWidth("160px");
        posterPreview.addClassName("movie-poster-preview");
        posterPreview.setVisible(false);

        lookupButton.addClickListener(e -> lookup());

        save.addThemeNames("primary");
        save.addClickListener(e -> save());
        cancelButton.addThemeNames("tertiary");
        cancelButton.addClickListener(e -> cancel());

        releaseYearField.setMin(1888);
        releaseYearField.setMax(2100);
        runtimeField.setMin(1);

        FormLayout form = new FormLayout(
                releaseYearField, directorField, runtimeField,
                genresField, watchedOnField, inCinemaField, commentsField);
        form.addClassName("movie-form");
        form.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("720px", 2));

        HorizontalLayout formRow = new HorizontalLayout(form, posterPreview);
        formRow.addClassName("movie-form-row");
        formRow.setAlignItems(FlexComponent.Alignment.START);

        HorizontalLayout titleRow = new HorizontalLayout(titleField, new FormAction("TMDB", lookupButton));
        titleRow.addClassName("movie-title-row");
        titleRow.setAlignItems(FlexComponent.Alignment.END);

        HorizontalLayout formActions = new HorizontalLayout(save, cancelButton);
        formActions.addClassName("movie-form-actions");

        addContent(heading,
                titleRow,
                lookupStatus,
                formRow,
                formActions);
        addDetachListener(event -> lookupRunner.cancel());
        formDirty = false;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        var idParameter = event.getRouteParameters().get("viewingId");
        if (idParameter.isEmpty()) {
            clearForm();
            return;
        }

        try {
            Long id = Long.valueOf(idParameter.get());
            Viewing viewing = service.getViewing(id);
            viewingId = id;
            populateForm(viewing);
        } catch (IllegalArgumentException e) {
            Notification.show("Viewing not found");
            event.rerouteTo(MoviesView.class);
        }
    }

    private void populateForm(Viewing viewing) {
        lookupRunner.cancel();
        lookupButton.setEnabled(true);
        clearValidation();
        lookupStatus.clear();
        MediaItem item = viewing.getMediaItem();
        heading.setText("Edit viewing");
        save.setText("Update");

        tmdbId = item.getTmdbId();
        posterPath = item.getPosterPath();
        titleField.setValue(item.getTitle());
        setInteger(releaseYearField, item.getReleaseYear());
        directorField.setValue(item.directorNames());
        setInteger(runtimeField, item.getRuntimeMinutes());
        genresField.setValue(Genre.displayNames(item.getGenres()));
        watchedOnField.setValue(viewing.getWatchedOn());
        inCinemaField.setValue(viewing.isInCinema());
        commentsField.setValue(textOrEmpty(viewing.getComments()));
        updatePoster(item.getTitle(), item.getPosterPath());
        formDirty = false;
    }

    private void save() {
        if (saving || !isValid()) {
            return;
        }
        setSaving(true);
        try {
            String title = titleField.getValue().trim();
            LogViewing input = new LogViewing(
                    title,
                    releaseYearField.getValue(),
                    parseDirectors(directorField.getValue()),
                    runtimeField.getValue(),
                    parseGenres(genresField.getValue()),
                    watchedOnField.getValue(),
                    inCinemaField.getValue(),
                    commentsField.getValue(),
                    tmdbId,
                    posterPath);

            if (viewingId == null) {
                logViewing(input);
                return;
            }

            service.updateViewing(viewingId, input);
            formDirty = false;
            Notification.show("Updated");
            UI.getCurrent().navigate(MoviesView.class);
        } catch (IllegalArgumentException e) {
            Notification.show(e.getMessage() != null ? e.getMessage() : "Unable to update viewing");
        } finally {
            setSaving(false);
        }
    }

    private void logViewing(LogViewing input) {
        try {
            finishLogging(input, null, false);
        } catch (AmbiguousMovieMatchException e) {
            MovieMatchDialog dialog = new MovieMatchDialog(
                    e.getCandidates(),
                    movie -> finishLogging(input, movie.getId(), false),
                    () -> finishLogging(input, null, true));
            dialog.open();
        }
    }

    private void finishLogging(LogViewing input, Long selectedMovieId, boolean createSeparate) {
        setSaving(true);
        try {
            if (createSeparate) {
                service.logViewingAsNew(input);
            } else if (selectedMovieId != null) {
                service.logViewing(input, selectedMovieId);
            } else {
                service.logViewing(input);
            }
            formDirty = false;
            clearForm();
            showSavedNotification();
        } catch (IllegalArgumentException e) {
            Notification.show(e.getMessage() != null ? e.getMessage() : "Unable to save viewing");
        } finally {
            setSaving(false);
        }
    }

    private void setSaving(boolean value) {
        saving = value;
        save.setEnabled(!value);
        cancelButton.setEnabled(!value);
    }

    private void cancel() {
        if (!formDirty) {
            UI.getCurrent().navigate(MoviesView.class);
            return;
        }
        ConfirmDialog dialog = discardDialog(() -> {
            formDirty = false;
            UI.getCurrent().navigate(MoviesView.class);
        }, () -> {
        });
        dialog.open();
    }

    @Override
    public void beforeLeave(BeforeLeaveEvent event) {
        if (!formDirty) {
            return;
        }
        var continuation = event.postpone();
        ConfirmDialog dialog = discardDialog(() -> {
            formDirty = false;
            continuation.proceed();
        }, continuation::cancel);
        dialog.open();
    }

    private ConfirmDialog discardDialog(Runnable onDiscard, Runnable onCancel) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Discard unsaved changes?");
        dialog.setText("Your changes to this viewing have not been saved.");
        dialog.setCancelable(true);
        dialog.setCancelText("Keep editing");
        dialog.setConfirmText("Discard changes");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(event -> onDiscard.run());
        dialog.addCancelListener(event -> onCancel.run());
        return dialog;
    }

    private void showSavedNotification() {
        Button viewMovies = new Button("View movies",
                event -> UI.getCurrent().navigate(MoviesView.class));
        Notification notification = new Notification(new Span("Viewing saved"), viewMovies);
        notification.setDuration(7000);
        notification.open();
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

    private List<String> parseDirectors(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return Arrays.stream(text.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    private void clearForm() {
        lookupRunner.cancel();
        lookupButton.setEnabled(true);
        clearValidation();
        lookupStatus.clear();
        viewingId = null;
        tmdbId = null;
        posterPath = null;
        heading.setText("Log a movie");
        save.setText("Save");
        titleField.clear();
        releaseYearField.clear();
        directorField.clear();
        runtimeField.clear();
        genresField.clear();
        inCinemaField.clear();
        commentsField.clear();
        watchedOnField.setValue(LocalDate.now());
        posterPreview.setVisible(false);
        formDirty = false;
    }

    private void lookup() {
        if (!lookupButton.isEnabled()) {
            return;
        }
        String title = titleField.getValue().trim();
        if (title.isEmpty()) {
            lookupRunner.cancel();
            lookupButton.setEnabled(true);
            setError(titleField, "Enter a title to look up on TMDB.");
            lookupStatus.clear();
            return;
        }

        clearError(titleField);
        lookupButton.setEnabled(false);
        lookupStatus.loading("Searching TMDB...");
        lookupRunner.search(title, releaseYearField.getValue(), matches -> {
            lookupButton.setEnabled(true);
            if (matches.isEmpty()) {
                lookupStatus.info("No TMDB matches found. Try another title.");
                return;
            }
            lookupStatus.clear();
            showLookupMatches(matches);
        }, message -> {
            lookupButton.setEnabled(true);
            lookupStatus.error(message, this::lookup);
        });
    }

    private void showLookupMatches(List<MovieLookup> matches) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Pick the right film");
        dialog.setWidth("640px");
        dialog.addClassName("movie-lookup-dialog");

        MovieLookupOptions options = new MovieLookupOptions(matches, "Use this movie", VaadinIcon.CHECK, m -> {
            fill(m);
            dialog.close();
        });

        dialog.add(options);
        dialog.getFooter().add(new Button("Cancel", UiComponents.icon(VaadinIcon.CLOSE),
                e -> dialog.close()));
        dialog.open();
    }

    private void fill(MovieLookup m) {
        tmdbId = m.tmdbId();
        posterPath = m.posterPath();
        titleField.setValue(m.title());
        setInteger(releaseYearField, m.releaseYear());
        directorField.setValue(String.join(", ", m.directors()));
        setInteger(runtimeField, m.runtimeMinutes());
        genresField.setValue(String.join(", ", m.genres()));
        updatePoster(m.title(), m.posterPath());

        lookupStatus.info("Details filled from TMDB. Review them before saving.");
    }

    private void updatePoster(String title, String path) {
        String url = TmdbImages.posterUrl(path, "w500");
        if (url != null) {
            posterPreview.setSrc(url);
            posterPreview.setAlt(title);
            posterPreview.setVisible(true);
        } else {
            posterPreview.setVisible(false);
        }
    }

    private void setInteger(IntegerField field, Integer value) {
        if (value == null) {
            field.clear();
        } else {
            field.setValue(value);
        }
    }

    private String textOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private boolean isValid() {
        clearValidation();
        boolean valid = true;
        if (titleField.getValue().isBlank()) {
            setError(titleField, "Title is required.");
            valid = false;
        }
        if (watchedOnField.isEmpty()) {
            setError(watchedOnField, "Watched date is required.");
            valid = false;
        }
        Integer year = releaseYearField.getValue();
        if (year != null && (year < 1888 || year > 2100)) {
            setError(releaseYearField, "Enter a year between 1888 and 2100.");
            valid = false;
        }
        Integer runtime = runtimeField.getValue();
        if (runtime != null && runtime < 1) {
            setError(runtimeField, "Runtime must be at least 1 minute.");
            valid = false;
        }
        return valid;
    }

    private void clearValidation() {
        clearError(titleField);
        clearError(watchedOnField);
        clearError(releaseYearField);
        clearError(runtimeField);
    }

    private void clearError(HasValidation field) {
        field.setInvalid(false);
        field.setErrorMessage(null);
    }

    private void setError(HasValidation field, String message) {
        field.setErrorMessage(message);
        field.setInvalid(true);
    }
}
