package com.ihu.escapehub.ui;

import com.ihu.escapehub.source.BookInfo;
import com.ihu.escapehub.source.BookSource;
import com.ihu.escapehub.source.PersonInfo;
import com.ihu.escapehub.source.PersonSource;
import com.ihu.escapehub.source.SourceUnavailableException;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;

@PermitAll
@Route(value = "search", layout = MainLayout.class)
@PageTitle("Αναζήτηση")
public class SearchView extends VerticalLayout {

    private final BookSource bookSource;
    private final PersonSource personSource;
    private final TextField queryField = new TextField("Τι ψάχνεις;");
    private final Paragraph emptyMessage = new Paragraph("Δεν βρέθηκαν αποτελέσματα.");
    private final Grid<BookInfo> bookGrid = new Grid<>(BookInfo.class, false);
    private final Grid<PersonInfo> personGrid = new Grid<>(PersonInfo.class, false);

    public SearchView(@Qualifier("openLibrarySource") BookSource bookSource,
                      @Qualifier("wikidataSource") PersonSource personSource) {
        this.bookSource = bookSource;
        this.personSource = personSource;

        add(new H2("Αναζήτηση στις πηγές"));
        add(new Paragraph("Ψάξε βιβλία στο Open Library ή πρόσωπα στο Wikidata για να βρεις τις απαντήσεις των γρίφων."));

        queryField.setWidth("320px");
        queryField.setClearButtonVisible(true);
        Button booksButton = new Button("Ψάξε βιβλία (Open Library)", e -> searchBooks());
        Button peopleButton = new Button("Ψάξε πρόσωπα (Wikidata)", e -> searchPeople());
        HorizontalLayout searchBar = new HorizontalLayout(queryField, booksButton, peopleButton);
        searchBar.setAlignItems(FlexComponent.Alignment.BASELINE);
        searchBar.setWrap(true);
        add(searchBar);

        bookGrid.addColumn(BookInfo::title).setHeader("Τίτλος").setFlexGrow(1);
        bookGrid.addColumn(BookInfo::author).setHeader("Συγγραφέας").setAutoWidth(true);
        bookGrid.addColumn(book -> book.firstPublishYear() > 0 ? String.valueOf(book.firstPublishYear()) : "-")
                .setHeader("Πρώτη έκδοση").setAutoWidth(true);

        personGrid.addColumn(PersonInfo::name).setHeader("Όνομα").setAutoWidth(true);
        personGrid.addColumn(PersonInfo::description).setHeader("Περιγραφή").setFlexGrow(1);
        personGrid.addColumn(person -> person.birthYear() == null ? "-" : String.valueOf(person.birthYear()))
                .setHeader("Έτος γέννησης").setAutoWidth(true);
        personGrid.addColumn(PersonInfo::birthPlace).setHeader("Τόπος γέννησης").setAutoWidth(true);
        personGrid.addColumn(PersonInfo::wikidataId).setHeader("Wikidata ID").setAutoWidth(true);

        emptyMessage.setVisible(false);
        bookGrid.setVisible(false);
        personGrid.setVisible(false);
        add(emptyMessage, bookGrid, personGrid);
    }

    private void searchBooks() {
        if (isQueryBlank()) {
            return;
        }
        try {
            List<BookInfo> books = bookSource.searchBooks(queryField.getValue());
            bookGrid.setItems(books);
            showResults(bookGrid, books.isEmpty());
        } catch (SourceUnavailableException ex) {
            showError(ex);
        }
    }

    private void searchPeople() {
        if (isQueryBlank()) {
            return;
        }
        try {
            List<PersonInfo> people = personSource.findPerson(queryField.getValue());
            personGrid.setItems(people);
            showResults(personGrid, people.isEmpty());
        } catch (SourceUnavailableException ex) {
            showError(ex);
        }
    }

    private boolean isQueryBlank() {
        if (queryField.getValue() == null || queryField.getValue().isBlank()) {
            Notification.show("Γράψε πρώτα τι θέλεις να ψάξεις.");
            return true;
        }
        return false;
    }

    private void showResults(Grid<?> grid, boolean empty) {
        bookGrid.setVisible(false);
        personGrid.setVisible(false);
        emptyMessage.setVisible(empty);
        grid.setVisible(!empty);
    }

    private void showError(SourceUnavailableException ex) {
        bookGrid.setVisible(false);
        personGrid.setVisible(false);
        emptyMessage.setVisible(false);
        Notification notification = Notification.show(ex.getMessage(), 5000, Notification.Position.MIDDLE);
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
