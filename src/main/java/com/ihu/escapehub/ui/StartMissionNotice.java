package com.ihu.escapehub.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

/**
 * Μήνυμα για ομάδα που ανοίγει αποστολή ή γρίφο χωρίς να έχει πατήσει «Ξεκίνα».
 * Χωρίς έναρξη δεν υπάρχει MissionRun, άρα ούτε πρόοδος ούτε χρόνος ολοκλήρωσης.
 */
public class StartMissionNotice extends VerticalLayout {

    public StartMissionNotice() {
        setPadding(false);
        add(new Paragraph("Η ομάδα σου δεν έχει ξεκινήσει ακόμα αυτή την αποστολή. "
                + "Πάτησε «Ξεκίνα» στον Κατάλογο, για να μετρήσει η πρόοδος και ο χρόνος σας."));
        add(new Button("Πήγαινε στον Κατάλογο", e -> UI.getCurrent().navigate(CatalogView.class)));
    }
}
