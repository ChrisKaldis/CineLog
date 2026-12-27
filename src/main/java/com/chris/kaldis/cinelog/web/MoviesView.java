package com.chris.kaldis.cinelog.web;

import com.chris.kaldis.cinelog.media.Genre;
import com.chris.kaldis.cinelog.media.MediaService;
import com.chris.kaldis.cinelog.media.Viewing;
import com.chris.kaldis.cinelog.tmdb.TmdbImages;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.time.LocalDate;
import java.util.stream.Collectors;

@Route("")
@PageTitle("CineLog - Movies")
public class MoviesView extends MainLayout {

    private final MediaService service;

    private final IntegerField yearFilter = new IntegerField("Year");
    private final Grid<Viewing> grid = new Grid<>(Viewing.class, false);

    public MoviesView(MediaService service) {
        super();
        this.service = service;

        yearFilter.setValue(LocalDate.now().getYear());
        yearFilter.setStepButtonsVisible(true);
        yearFilter.addValueChangeListener(e -> refresh());
        yearFilter.setMin(1888);
        yearFilter.setMax(2100);

        configureGrid();

        addContent(yearFilter);
        addAndExpandContent(grid);

        refresh();
    }

    private void configureGrid() {
        grid.addComponentColumn(viewing -> {
            String url = TmdbImages.posterUrl(viewing.getMediaItem().getPosterPath(), "w154");
            if (url == null) {
                return new Span();
            }
            Image poster = new Image(url, viewing.getMediaItem().getTitle());
            poster.setWidth("64px");
            poster.addClassName("poster-thumb");
            return poster;
        }).setHeader("Poster");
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
        grid.addComponentColumn(viewing -> {
            Button edit = new Button("Edit", e -> UI.getCurrent().navigate("edit/" + viewing.getId()));
            edit.addThemeNames("tertiary");
            Button delete = new Button("Delete", e -> confirmDelete(viewing));
            delete.addThemeNames("tertiary", "error");
            HorizontalLayout actions = new HorizontalLayout(edit, delete);
            actions.setPadding(false);
            actions.setSpacing(false);
            return actions;
        }).setHeader("Actions").setAutoWidth(true);
        grid.setSizeFull();
    }

    private void confirmDelete(Viewing viewing) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Delete viewing?");
        dialog.setText("Delete the viewing of " + viewing.getMediaItem().getTitle()
                + " on " + viewing.getWatchedOn() + "?");
        dialog.setCancelable(true);
        dialog.setConfirmText("Delete");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(e -> {
            service.deleteViewing(viewing.getId());
            refresh();
            Notification.show("Viewing deleted");
        });
        dialog.open();
    }

    private void refresh() {
        Integer year = yearFilter.getValue();
        if (year == null) {
            grid.setItems();
            return;
        }
        grid.setItems(service.viewingsForYear(year));
    }
}
