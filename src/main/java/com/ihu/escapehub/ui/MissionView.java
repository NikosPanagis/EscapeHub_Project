package com.ihu.escapehub.ui;

import com.ihu.escapehub.mission.EvidenceDefinition;
import com.ihu.escapehub.mission.MissionDefinition;
import com.ihu.escapehub.mission.MissionLoader;
import com.ihu.escapehub.mission.PathDefinition;
import com.ihu.escapehub.mission.PuzzleDefinition;
import com.ihu.escapehub.puzzle.PuzzleService;
import com.ihu.escapehub.puzzle.PuzzleStatus;
import com.ihu.escapehub.team.CurrentTeamService;
import com.ihu.escapehub.team.Team;
import com.ihu.escapehub.unlock.UnlockService;
import com.ihu.escapehub.progress.MissionProgress;
import com.ihu.escapehub.progress.ProgressService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.OptionalParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.time.Duration;

@PermitAll
@Route(value = "mission", layout = MainLayout.class)
@PageTitle("Αποστολή")
public class MissionView extends VerticalLayout implements HasUrlParameter<String> {

    private final MissionLoader missionLoader;
    private final UnlockService unlockService;
    private final PuzzleService puzzleService;
    private final CurrentTeamService currentTeamService;
    private final ProgressService progressService;

    public MissionView(MissionLoader missionLoader,
                       UnlockService unlockService,
                       PuzzleService puzzleService,
                       CurrentTeamService currentTeamService,
                       ProgressService progressService) {
        this.missionLoader = missionLoader;
        this.unlockService = unlockService;
        this.puzzleService = puzzleService;
        this.currentTeamService = currentTeamService;
        this.progressService = progressService;
    }

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter String missionId) {
        removeAll();
        Optional<MissionDefinition> mission = missionId == null
                ? missionLoader.findAll().stream().findFirst()
                : missionLoader.findById(missionId);
        if (mission.isEmpty()) {
            add(new H2("Η αποστολή δεν βρέθηκε."));
            return;
        }
        add(new H2(mission.get().title()), new Paragraph(mission.get().description()));

        Optional<Team> team = currentTeamService.currentTeam();
        if (team.isEmpty()) {
            add(new NoTeamNotice());
            return;
        }
        add(new Paragraph("Ομάδα: " + team.get().getName()));
        if (!progressService.hasStarted(team.get().getId(), mission.get().id())) {
            add(new StartMissionNotice());
            return;
        }
        progressService.getProgress(team.get().getId(), mission.get().id()).ifPresent(this::showProgress);
        showPaths(mission.get(), team.get().getId());
    }

    private void showPaths(MissionDefinition mission, Long teamId) {
        List<PathDefinition> paths = mission.paths() == null ? List.of() : mission.paths();
        if (paths.isEmpty()) {
            add(new Paragraph("Η αποστολή δεν έχει ακόμα διαδρομές."));
            return;
        }
        Set<String> openStages = unlockService.unlockedStages(teamId, mission.id());
        for (PathDefinition path : paths) {
            add(pathSection(path, openStages.contains(path.id()), teamId));
        }
    }

    private void showProgress(MissionProgress progress) {
        if (progress.finishedAt() != null) {
            Duration time = Duration.between(progress.startedAt(), progress.finishedAt());
            add(new H3("Η αποστολή ολοκληρώθηκε! Χρόνος ομάδας: " + formatDuration(time)));
        }
        int solved = progress.solvedCount();
        int total = progress.totalPuzzles();
        int percent = total == 0 ? 0 : solved * 100 / total;
        add(new Paragraph("Πρόοδος της ομάδας: " + solved + " από " + total + " γρίφοι (" + percent + "%)"));
        if (total > 0) {
            add(new ProgressBar(0, total, solved));
        }
    }

    static String formatDuration(Duration d) {
        long hours = d.toHours();
        long minutes = d.toMinutesPart();
        if (hours == 0 && minutes == 0) {
            return "λιγότερο από 1 λ";
        }
        return hours > 0 ? hours + " ώ " + minutes + " λ" : minutes + " λ";
    }

    private VerticalLayout pathSection(PathDefinition path, boolean unlocked, Long teamId) {
        VerticalLayout section = new VerticalLayout();
        section.setPadding(false);

        Icon icon = unlocked ? VaadinIcon.UNLOCK.create() : VaadinIcon.LOCK.create();
        HorizontalLayout header = new HorizontalLayout(icon, new H3(path.title()));
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        section.add(header);

        if (!unlocked) {
            section.add(new Paragraph(lockedText(path, missionLoader)));
        }

        List<PuzzleDefinition> puzzles = path.puzzles() == null ? List.of() : path.puzzles();
        for (PuzzleDefinition puzzle : puzzles) {
            section.add(puzzleRow(puzzle, unlocked, teamId));
        }
        return section;
    }

    private HorizontalLayout puzzleRow(PuzzleDefinition puzzle, boolean unlocked, Long teamId) {
        boolean solved = puzzleService.status(teamId, puzzle.id()) == PuzzleStatus.SOLVED;
        Span label = new Span("Γρίφος " + puzzle.id() + ": " + (solved ? "λυμένος" : "άλυτος"));
        Button play = new Button("Λύσε τον", e -> UI.getCurrent().navigate(PuzzleView.class, puzzle.id()));
        play.setEnabled(unlocked && !solved);
        HorizontalLayout row = new HorizontalLayout(label, play);
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        return row;
    }

    static String lockedText(PathDefinition path, MissionLoader missionLoader) {
        List<String> labels = path.safeRequires().stream()
                .map(key -> missionLoader.findEvidence(key).map(EvidenceDefinition::label).orElse("ένα στοιχείο"))
                .toList();
        return "Κλειδωμένη. Χρειάζονται " + labels.size() + " στοιχεία: " + String.join(", ", labels);
    }
}
