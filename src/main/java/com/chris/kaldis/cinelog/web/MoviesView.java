package com.chris.kaldis.cinelog.web;

import com.chris.kaldis.cinelog.media.MediaService;
import com.chris.kaldis.cinelog.media.Viewing;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.time.LocalDate;
import java.util.List;

@Route("")
@PageTitle("CineLog - Movies")
public class MoviesView extends MainLayout {

    private final MediaService service;

    private final IntegerField yearFilter = new IntegerField("Year");
    private final MoviePosterGrid<Viewing> posters;

    public MoviesView(MediaService service) {
        super();
        this.service = service;
        this.posters = new MoviePosterGrid<>(Viewing::getMediaItem, this::showDetails);

        yearFilter.setValue(LocalDate.now().getYear());
        yearFilter.setStepButtonsVisible(true);
        yearFilter.addValueChangeListener(e -> refresh());
        yearFilter.setMin(1888);
        yearFilter.setMax(2100);

        addContent(yearFilter);
        addAndExpandContent(posters);

        refresh();
    }

    private void showDetails(Viewing viewing) {
        MovieDetailsDialog dialog = new MovieDetailsDialog(viewing.getMediaItem(), viewing);

        Button edit = new Button("Edit", e -> {
            dialog.close();
            UI.getCurrent().navigate("edit/" + viewing.getId());
        });
        edit.addThemeNames("tertiary");
        Button delete = new Button("Delete", e -> {
            dialog.close();
            confirmDelete(viewing);
        });
        delete.addThemeNames("tertiary", "error");
        Button close = new Button("Close", e -> dialog.close());
        dialog.getFooter().add(edit, delete, close);
        dialog.open();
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
            posters.setItems(List.of());
            return;
        }
        posters.setItems(service.viewingsForYear(year));
    }
}
