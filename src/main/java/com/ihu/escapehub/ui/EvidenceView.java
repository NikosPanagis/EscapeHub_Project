package com.ihu.escapehub.ui;

import com.ihu.escapehub.evidence.EvidenceEntry;
import com.ihu.escapehub.evidence.EvidenceService;
import com.ihu.escapehub.mission.EvidenceDefinition;
import com.ihu.escapehub.mission.MissionLoader;
import com.ihu.escapehub.team.CurrentTeamService;
import com.ihu.escapehub.team.Team;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@PermitAll
@Route(value = "evidence", layout = MainLayout.class)
@PageTitle("Ημερολόγιο στοιχείων")
public class EvidenceView extends VerticalLayout {

    private static final DateTimeFormatter FOUND_AT_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public EvidenceView(EvidenceService evidenceService, CurrentTeamService currentTeamService,
                        MissionLoader missionLoader) {
        add(new H2("Ημερολόγιο στοιχείων"));

        Optional<Team> team = currentTeamService.currentTeam();
        if (team.isEmpty()) {
            add(new NoTeamNotice());
            return;
        }
        add(new Paragraph("Ομάδα: " + team.get().getName()));

        List<EvidenceEntry> entries = evidenceService.listForTeam(team.get().getId());
        if (entries.isEmpty()) {
            add(new Paragraph("Η ομάδα δεν έχει βρει ακόμα στοιχεία."));
            return;
        }

        Grid<EvidenceEntry> grid = new Grid<>(EvidenceEntry.class, false);
        grid.addColumn(entry -> missionLoader.findEvidence(entry.getEvidenceKey())
                .map(EvidenceDefinition::label)
                .orElse(entry.getEvidenceKey())).setHeader("Στοιχείο");
        grid.addColumn(EvidenceEntry::getDescription).setHeader("Περιγραφή");
        grid.addColumn(EvidenceEntry::getFoundBy).setHeader("Ποιος");
        grid.addColumn(entry -> entry.getFoundAt().format(FOUND_AT_FORMAT)).setHeader("Πότε");
        grid.setItems(entries);
        add(grid);
    }
}
