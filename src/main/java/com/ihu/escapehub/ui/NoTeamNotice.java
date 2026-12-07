package com.ihu.escapehub.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

public class NoTeamNotice extends VerticalLayout {

    public NoTeamNotice() {
        setPadding(false);
        add(new Paragraph("Δεν ανήκεις ακόμα σε ομάδα. Φτιάξε μια ή μπες σε μια υπάρχουσα για να παίξεις."));
        add(new Button("Πήγαινε στις Ομάδες", e -> UI.getCurrent().navigate(TeamView.class)));
    }
}
