package com.chris.kaldis.cinelog.web;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Footer;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.RouterLink;

/** Shared header and footer with navigation between the app pages. */
public abstract class MainLayout extends VerticalLayout {

    private final VerticalLayout content = new VerticalLayout();

    protected MainLayout() {
        setSizeFull();

        H2 title = new H2("CineLog");

        RouterLink moviesLink = new RouterLink("Movies", MoviesView.class);
        moviesLink.addClassName("nav-link");
        RouterLink addLink = new RouterLink("Add movie", AddMovieView.class);
        addLink.addClassName("nav-link");
        HorizontalLayout nav = new HorizontalLayout(moviesLink, addLink);

        HorizontalLayout header = new HorizontalLayout(title, nav);
        header.setWidthFull();
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

        Anchor tmdbLink = new Anchor("https://www.themoviedb.org/", "TMDB");
        tmdbLink.setTarget("_blank");
        tmdbLink.getElement().setAttribute("rel", "noopener noreferrer");
        Footer footer = new Footer(
                new Span("Movie data and images from "),
                tmdbLink,
                new Span(". This product uses the TMDB API but is not endorsed or certified by TMDB."));
        footer.addClassName("app-footer");

        content.setPadding(false);
        content.setWidthFull();

        add(header);
        addAndExpand(content);
        add(footer);
    }

    protected void addContent(Component... components) {
        content.add(components);
    }

    protected void addAndExpandContent(Component component) {
        content.addAndExpand(component);
    }
}
