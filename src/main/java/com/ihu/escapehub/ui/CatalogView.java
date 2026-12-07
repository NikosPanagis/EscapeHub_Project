package com.ihu.escapehub.ui;

import com.ihu.escapehub.mission.CatalogService;
import com.ihu.escapehub.mission.MissionDefinition;
import com.ihu.escapehub.team.CurrentTeamService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import java.util.Optional;

@PermitAll
@Route(value = "", layout = MainLayout.class)
@PageTitle("Κατάλογος αποστολών")
public class CatalogView extends VerticalLayout {

    private final CatalogService catalogService;
    private final CurrentTeamService currentTeamService;

    public CatalogView(CatalogService catalogService, CurrentTeamService currentTeamService) {
        this.catalogService = catalogService;
        this.currentTeamService = currentTeamService;

        add(new H2("Κατάλογος αποστολών"));
        currentTeamService.currentTeam().ifPresentOrElse(
                team -> add(new Paragraph("Παίζεις με την ομάδα: " + team.getName())),
                () -> add(new NoTeamNotice()));

        Grid<MissionDefinition> grid = new Grid<>(MissionDefinition.class, false);
        grid.addColumn(MissionDefinition::title).setHeader("Τίτλος").setAutoWidth(true);
        grid.addColumn(MissionDefinition::description).setHeader("Περιγραφή").setFlexGrow(1);
        grid.addComponentColumn(mission -> {
            Button start = new Button("Ξεκίνα", e -> startMission(mission));
            start.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            return start;
        }).setHeader("");
        grid.setItems(catalogService.listMissions());
        add(grid);
    }

    private void startMission(MissionDefinition mission) {
        Optional<Long> teamId = currentTeamService.currentTeamId();
        if (teamId.isEmpty()) {
            Notification.show("Πρώτα φτιάξε ή μπες σε μια ομάδα.");
            UI.getCurrent().navigate(TeamView.class);
            return;
        }
        try {
            catalogService.start(teamId.get(), mission.id());
            Notification.show("Η αποστολή «" + mission.title() + "» ξεκίνησε!");
            UI.getCurrent().navigate(MissionView.class, mission.id());
        } catch (IllegalArgumentException ex) {
            Notification.show(ex.getMessage());
        }
    }
}
