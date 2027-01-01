package com.chris.kaldis.cinelog.web;

import com.chris.kaldis.cinelog.media.MediaService;
import com.chris.kaldis.cinelog.media.Viewing;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.ArrayList;
import java.util.List;

@Route("")
@PageTitle("CineLog - Movies")
public class MoviesView extends MainLayout {

    private static final String ALL_YEARS = "All years";

    private final MediaService service;

    private final Select<String> yearFilter = new Select<>("Year");
    private final MoviePosterGrid<Viewing> posters;
    private final Span resultCount = new Span();
    private boolean updatingYearFilter;
    private List<String> yearOptions = List.of();

    public MoviesView(MediaService service) {
        super();
        this.service = service;
        this.posters = new MoviePosterGrid<>(Viewing::getMediaItem, this::showDetails);

        yearFilter.setWidth("220px");
        yearFilter.addValueChangeListener(e -> {
            if (!updatingYearFilter) {
                refresh();
            }
        });

        resultCount.addClassName("movies-result-count");
        resultCount.getElement().setAttribute("role", "status");
        HorizontalLayout filterRow = new HorizontalLayout(yearFilter, resultCount);
        filterRow.addClassName("movies-filter-row");
        filterRow.setAlignItems(FlexComponent.Alignment.END);

        addContent(new H2("My movies"), filterRow);
        addAndExpandContent(posters);

        refresh();
    }

    private void showDetails(Viewing viewing) {
        MovieDetailsDialog dialog = new MovieDetailsDialog(viewing.getMediaItem(), viewing);

        Button edit = UiComponents.button("Edit", VaadinIcon.EDIT);
        edit.addThemeNames("tertiary");
        edit.addClickListener(e -> {
            dialog.close();
            UI.getCurrent().navigate("edit/" + viewing.getId());
        });
        Button delete = UiComponents.button("Delete", VaadinIcon.TRASH);
        delete.addThemeNames("error");
        delete.addClickListener(e -> {
            dialog.close();
            confirmDelete(viewing);
        });
        Button close = UiComponents.button("Close", VaadinIcon.CLOSE);
        close.addThemeNames("tertiary");
        close.addClickListener(e -> dialog.close());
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
        posters.showLoading("Loading viewings...");
        resultCount.setText("Loading...");
        try {
            updateYearOptions();
            String selection = yearFilter.getValue();
            Integer year = selection == null || ALL_YEARS.equals(selection)
                    ? null : Integer.valueOf(selection);
            posters.setEmptyState(VaadinIcon.FILM, year == null
                    ? "No viewings logged yet. Add your first movie."
                    : "No viewings logged for " + year + ".");
            List<Viewing> viewings = year == null
                    ? service.viewings()
                    : service.viewingsForYear(year);
            posters.setItems(viewings);
            String scope = year == null ? "" : " in " + year;
            resultCount.setText(viewings.size()
                    + (viewings.size() == 1 ? " viewing" : " viewings")
                    + scope + " · newest first");
        } catch (RuntimeException e) {
            resultCount.setText("");
            posters.showError("Unable to load viewings. Please try again.", this::refresh);
        }
    }

    private void updateYearOptions() {
        List<String> options = new ArrayList<>();
        options.add(ALL_YEARS);
        service.viewingYears().forEach(year -> options.add(String.valueOf(year)));

        String selected = yearFilter.getValue();
        updatingYearFilter = true;
        try {
            if (!options.equals(yearOptions)) {
                yearFilter.setItems(options);
                yearOptions = options;
            }
            String target = selected != null && options.contains(selected) ? selected : ALL_YEARS;
            if (!target.equals(yearFilter.getValue())) {
                yearFilter.setValue(target);
            }
        } finally {
            updatingYearFilter = false;
        }
    }
}
