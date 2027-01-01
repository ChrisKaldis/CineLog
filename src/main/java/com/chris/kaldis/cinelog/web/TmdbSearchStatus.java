package com.chris.kaldis.cinelog.web;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.VaadinIcon;

/** Inline feedback for TMDB searches. */
final class TmdbSearchStatus extends Div {

    TmdbSearchStatus() {
        addClassName("search-status");
        setVisible(false);
    }

    void loading(String message) {
        show(UiComponents.loading(message));
    }

    void info(String message) {
        show(UiComponents.state(VaadinIcon.INFO_CIRCLE, message));
    }

    void error(String message, Runnable retryHandler) {
        show(UiComponents.error(message, retryHandler));
    }

    void clear() {
        setVisible(false);
        removeAll();
    }

    private void show(Component content) {
        removeAll();
        add(content);
        setVisible(true);
    }
}
