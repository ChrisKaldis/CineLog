package com.chris.kaldis.cinelog.web;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.progressbar.ProgressBar;

/** Shared icon and status components for the web UI. */
final class UiComponents {

    private UiComponents() {
    }

    static Icon icon(VaadinIcon icon) {
        Icon component = new Icon(icon);
        component.getElement().setAttribute("aria-hidden", "true");
        return component;
    }

    static Button button(String text, VaadinIcon icon) {
        return new Button(text, icon(icon));
    }

    static Button iconButton(VaadinIcon icon, String label) {
        Button button = new Button(icon(icon));
        button.setAriaLabel(label);
        button.getElement().setAttribute("title", label);
        button.addThemeNames("tertiary");
        return button;
    }

    static Div state(VaadinIcon icon, String message) {
        Div state = new Div(icon(icon), message(message));
        state.addClassName("ui-state");
        state.getElement().setAttribute("role", "status");
        return state;
    }

    static Div loading(String message) {
        ProgressBar progress = new ProgressBar();
        progress.setIndeterminate(true);
        progress.setWidth("120px");
        Div state = new Div(progress, message(message));
        state.addClassName("ui-state");
        state.addClassName("ui-state-loading");
        state.getElement().setAttribute("role", "status");
        return state;
    }

    static Div error(String message, Runnable retryHandler) {
        Div state = state(VaadinIcon.WARNING, message);
        state.addClassName("ui-state-error");
        state.getElement().setAttribute("role", "alert");
        if (retryHandler != null) {
            Button retry = button("Try again", VaadinIcon.REFRESH);
            retry.addThemeNames("tertiary");
            retry.addClickListener(event -> retryHandler.run());
            state.add(retry);
        }
        return state;
    }

    private static Span message(String message) {
        Span text = new Span(message);
        text.addClassName("ui-state-message");
        return text;
    }
}
