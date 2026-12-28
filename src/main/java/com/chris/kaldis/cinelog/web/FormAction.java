package com.chris.kaldis.cinelog.web;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

/** A button with a label so it lines up with labeled form fields. */
public class FormAction extends VerticalLayout {

    public FormAction(String label, Button button) {
        setPadding(false);
        setSpacing(false);
        setAlignItems(FlexComponent.Alignment.START);
        addClassName("form-action");

        Span labelSpan = new Span(label);
        labelSpan.addClassName("form-action-label");
        button.addClassName("form-action-button");
        add(labelSpan, button);
    }
}
