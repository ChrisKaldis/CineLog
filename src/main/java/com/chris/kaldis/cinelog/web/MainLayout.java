package com.chris.kaldis.cinelog.web;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Footer;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.RouterLink;

/** Shared responsive navigation and footer with links between the app pages. */
public abstract class MainLayout extends HorizontalLayout {

    private final VerticalLayout content = new VerticalLayout();

    protected MainLayout() {
        setSizeFull();
        setPadding(false);
        setSpacing(false);
        addClassName("app-shell");

        H2 title = new H2("CineLog");
        title.addClassName("app-title");

        RouterLink moviesLink = navLink("Movies", MoviesView.class, VaadinIcon.FILM);
        RouterLink wishlistLink = navLink("Wishlist", WishlistView.class, VaadinIcon.BOOKMARK);
        RouterLink addLink = navLink("Add movie", AddMovieView.class, VaadinIcon.PLUS);
        addLink.setHighlightCondition((link, event) -> {
            String path = event.getLocation().getPath();
            return path.equals("add") || path.startsWith("edit/");
        });
        VerticalLayout nav = new VerticalLayout(moviesLink, wishlistLink, addLink);
        nav.addClassName("app-nav");
        nav.setPadding(false);
        nav.setSpacing(false);

        Button themeToggle = UiComponents.iconButton(VaadinIcon.MOON, "Switch to dark theme");
        themeToggle.addClassName("theme-toggle");
        themeToggle.getElement().setAttribute("data-theme-toggle", "true");
        themeToggle.addAttachListener(event -> themeToggle.getElement().executeJs(
                "window.cineLogTheme.sync(this)"));
        themeToggle.addClickListener(event -> themeToggle.getElement().executeJs(
                "window.cineLogTheme.toggle()"));

        VerticalLayout sidebar = new VerticalLayout(title, nav, themeToggle);
        sidebar.addClassName("app-sidebar");
        sidebar.setWidth("220px");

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
        main.addAndExpand(content);
        main.add(footer);

        add(sidebar);
        addAndExpand(main);
    }

    private RouterLink navLink(String label, Class<? extends Component> target, VaadinIcon icon) {
        RouterLink link = new RouterLink(target);
        Span labelSpan = new Span(label);
        labelSpan.addClassName("nav-label");
        link.add(UiComponents.icon(icon), labelSpan);
        link.addClassName("nav-link");
        link.setHighlightAction((component, active) -> {
            component.getElement().setAttribute("highlight", active);
            if (active) {
                component.getElement().setAttribute("aria-current", "page");
            } else {
                component.getElement().removeAttribute("aria-current");
            }
        });
        return link;
    }

    protected void addContent(Component... components) {
        content.add(components);
    }

    protected void addAndExpandContent(Component component) {
        content.addAndExpand(component);
    }
}
