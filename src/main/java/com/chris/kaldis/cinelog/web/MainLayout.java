package com.chris.kaldis.cinelog.web;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Footer;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.RouterLink;

/** Shared left navigation and footer with links between the app pages. */
public abstract class MainLayout extends HorizontalLayout {

    private final VerticalLayout content = new VerticalLayout();

    protected MainLayout() {
        setSizeFull();
        setPadding(false);
        setSpacing(false);

        H2 title = new H2("CineLog");
        title.addClassName("app-title");

        RouterLink moviesLink = new RouterLink("Movies", MoviesView.class);
        moviesLink.addClassName("nav-link");
        RouterLink wishlistLink = new RouterLink("Wishlist", WishlistView.class);
        wishlistLink.addClassName("nav-link");
        RouterLink addLink = new RouterLink("Add movie", AddMovieView.class);
        addLink.addClassName("nav-link");
        VerticalLayout nav = new VerticalLayout(moviesLink, wishlistLink, addLink);
        nav.addClassName("app-nav");
        nav.setPadding(false);
        nav.setSpacing(false);

        VerticalLayout sidebar = new VerticalLayout(title, nav);
        sidebar.addClassName("app-sidebar");
        sidebar.setWidth("220px");
        sidebar.setHeightFull();

        Anchor tmdbLink = new Anchor("https://www.themoviedb.org/", "TMDB");
        tmdbLink.setTarget("_blank");
        tmdbLink.getElement().setAttribute("rel", "noopener noreferrer");
        Footer footer = new Footer(
                new Span("Movie data and images from "),
                tmdbLink,
                new Span(". This product uses the TMDB API but is not endorsed or certified by TMDB."));
        footer.addClassName("app-footer");
        footer.setWidthFull();

        content.setPadding(true);
        content.setSpacing(false);
        content.setWidthFull();
        content.addClassName("app-content");

        VerticalLayout main = new VerticalLayout();
        main.addClassName("app-main");
        main.setPadding(false);
        main.setSpacing(false);
        main.setHeightFull();
        main.addAndExpand(content);
        main.add(footer);

        add(sidebar);
        addAndExpand(main);
    }

    protected void addContent(Component... components) {
        content.add(components);
    }

    protected void addAndExpandContent(Component component) {
        content.addAndExpand(component);
    }
}
