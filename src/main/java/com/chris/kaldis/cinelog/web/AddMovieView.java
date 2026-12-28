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
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import org.springframework.web.client.RestClientException;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Route("add")
@RouteAlias("edit/:viewingId")
@PageTitle("CineLog - Add movie")
public class AddMovieView extends MainLayout implements BeforeEnterObserver {

    // Transparent 1x1 gif so the preview always has a valid src before a poster is chosen.
    private static final String BLANK_POSTER =
            "data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7";

    private final MediaService service;
    private final TmdbLookupService lookupService;

    private Long viewingId;
    private Integer tmdbId;
    private String posterPath;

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
    private final Button save = new Button("Save");

    public AddMovieView(MediaService service, TmdbLookupService lookupService) {
        super();
        this.service = service;
        this.lookupService = lookupService;

        titleField.setRequiredIndicatorVisible(true);
        watchedOnField.setValue(LocalDate.now());
        commentsField.setWidth("100%");

        posterPreview.setWidth("160px");
        posterPreview.setVisible(false);

        Button lookup = new Button("Look up on TMDB", e -> lookup());

        save.addThemeNames("primary");
        save.addClickListener(e -> save());

        releaseYearField.setMin(1888);
        releaseYearField.setMax(2100);
        runtimeField.setMin(1);

        FormLayout form = new FormLayout(
                releaseYearField, directorField, runtimeField,
                genresField, watchedOnField, inCinemaField, commentsField);
        form.setResponsiveSteps(new FormLayout.ResponsiveStep("0", 2));

        HorizontalLayout formRow = new HorizontalLayout(form, posterPreview);
        formRow.setAlignItems(FlexComponent.Alignment.START);

        HorizontalLayout titleRow = new HorizontalLayout(titleField, new FormAction("TMDB", lookup));
        titleRow.setAlignItems(FlexComponent.Alignment.END);

        addContent(heading,
                titleRow,
                formRow,
                save);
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
    }

    private void save() {
        String title = titleField.getValue().trim();
        if (title.isEmpty() || watchedOnField.isEmpty()) {
            Notification.show("Title and watched date are required");
            return;
        }

        if (!isValid()) {
            return;
        }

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

        try {
            service.updateViewing(viewingId, input);
            Notification.show("Updated");
            UI.getCurrent().navigate(MoviesView.class);
        } catch (IllegalArgumentException e) {
            Notification.show(e.getMessage() != null ? e.getMessage() : "Unable to update viewing");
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
        try {
            if (createSeparate) {
                service.logViewingAsNew(input);
            } else if (selectedMovieId != null) {
                service.logViewing(input, selectedMovieId);
            } else {
                service.logViewing(input);
            }
            Notification.show("Saved");
            clearForm();
        } catch (IllegalArgumentException e) {
            Notification.show(e.getMessage() != null ? e.getMessage() : "Unable to save viewing");
        }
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
    }

    private void lookup() {
        if (titleField.isEmpty()) {
            Notification.show("Enter a title first");
            return;
        }
        List<MovieLookup> matches;
        try {
            matches = lookupService.findMatches(titleField.getValue().trim(), releaseYearField.getValue(), 5);
        } catch (RestClientException e) {
            Notification.show("TMDB lookup failed. Check TMDB_ACCESS_TOKEN and your connection.");
            return;
        }
        if (matches.isEmpty()) {
            Notification.show("No TMDB match found");
            return;
        }

        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Pick the right film");

        VerticalLayout options = createOptions(matches, dialog);

        dialog.add(options);
        dialog.getFooter().add(new Button("Cancel", e -> dialog.close()));
        dialog.open();
    }

    private VerticalLayout createOptions(List<MovieLookup> matches, Dialog dialog) {
        VerticalLayout options = new VerticalLayout();
        for (MovieLookup m : matches) {
            String year = m.releaseYear() == null ? "unknown year" : String.valueOf(m.releaseYear());
            String directors = m.directors().isEmpty() ? "unknown director" : String.join(", ", m.directors());
            Button option = new Button(m.title() + " (" + year + ") · " + directors, e -> {
                fill(m);
                dialog.close();
            });
            option.setWidthFull();
            options.add(option);
        }
        return options;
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

        Notification.show("Filled in from TMDB");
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
        Integer year = releaseYearField.getValue();
        if (year != null && (year < 1888 || year > 2100)) {
            Notification.show("Release year must be between 1888 and 2100");
            return false;
        }
        Integer runtime = runtimeField.getValue();
        if (runtime != null && runtime < 1) {
            Notification.show("Runtime must be at least 1 minute");
            return false;
        }
        return true;
    }
}
