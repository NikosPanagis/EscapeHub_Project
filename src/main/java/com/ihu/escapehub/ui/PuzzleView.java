package com.ihu.escapehub.ui;

import com.ihu.escapehub.mission.PuzzleDefinition;
import com.ihu.escapehub.puzzle.PuzzleService;
import com.ihu.escapehub.puzzle.PuzzleStatus;
import com.ihu.escapehub.team.CurrentTeamService;
import com.ihu.escapehub.unlock.StageLockedException;
import com.ihu.escapehub.user.User;
import com.ihu.escapehub.progress.ProgressService;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.OptionalParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import java.util.Optional;

@PermitAll
@Route(value = "puzzle", layout = MainLayout.class)
@PageTitle("Γρίφος")
public class PuzzleView extends VerticalLayout implements HasUrlParameter<String> {

    private final PuzzleService puzzleService;
    private final CurrentTeamService currentTeamService;
    private final CoopBroadcaster coopBroadcaster;
    private final ProgressService progressService;
    private String missionId;

    public PuzzleView(PuzzleService puzzleService,
                      CurrentTeamService currentTeamService,
                      CoopBroadcaster coopBroadcaster,
                      ProgressService progressService) {
        this.puzzleService = puzzleService;
        this.currentTeamService = currentTeamService;
        this.coopBroadcaster = coopBroadcaster;
        this.progressService = progressService;
        setMaxWidth("600px");
    }

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter String puzzleId) {
        removeAll();
        add(new H2("Επίλυση Γρίφου"));

        Optional<PuzzleDefinition> puzzle = puzzleId == null
                ? puzzleService.getFirstAvailablePuzzle()
                : puzzleService.findPuzzleDefinition(puzzleId);
        if (puzzle.isEmpty()) {
            add(new Paragraph("Δεν βρέθηκε διαθέσιμος γρίφος."));
            return;
        }
        Optional<Long> teamId = currentTeamService.currentTeamId();
        if (teamId.isEmpty()) {
            add(new NoTeamNotice());
            return;
        }
        missionId = puzzleService.missionIdOf(puzzle.get().id()).orElse(null);
        if (missionId != null && !progressService.hasStarted(teamId.get(), missionId)) {
            add(new StartMissionNotice());
            return;
        }
        if ("sequence".equalsIgnoreCase(puzzle.get().type() == null ? "" : puzzle.get().type().trim())) {
            showSequencePuzzle(puzzle.get(), teamId.get());
            return;
        }
        showPuzzle(puzzle.get(), teamId.get());
    }

    private void showPuzzle(PuzzleDefinition puzzle, Long teamId) {
        add(new Paragraph(puzzle.question()));

        if (puzzleService.status(teamId, puzzle.id()) == PuzzleStatus.SOLVED) {
            showSolved();
            return;
        }

        // Γρίφος συνεργασίας: δική του οθόνη (CoopPuzzlePanel), #25.
        if ("coop".equalsIgnoreCase(puzzle.type() == null ? "" : puzzle.type().trim())) {
            String username = currentTeamService.currentUser().map(User::getUsername).orElse(null);
            add(new CoopPuzzlePanel(puzzleService, puzzle, teamId, username, this::showSolved, coopBroadcaster));
            return;
        }

        TextField answerField = new TextField("Η απάντησή σου");
        answerField.setWidthFull();
        Button submitButton = new Button("Απάντηση");
        submitButton.addClickListener(e -> submit(puzzle, teamId, answerField, submitButton));
        submitButton.addClickShortcut(Key.ENTER);
        add(answerField, submitButton);
    }

    private void submit(PuzzleDefinition puzzle, Long teamId, TextField answerField, Button submitButton) {
        if (puzzleService.status(teamId, puzzle.id()) == PuzzleStatus.SOLVED) {
            showMessage("Ο γρίφος λύθηκε μόλις από άλλο μέλος της ομάδας.", NotificationVariant.LUMO_CONTRAST);
            answerField.setEnabled(false);
            submitButton.setEnabled(false);
            showSolved();
            return;
        }
        try {
            String username = currentTeamService.currentUser().map(User::getUsername).orElse(null);
            PuzzleStatus result = puzzleService.submit(teamId, username, puzzle.id(), answerField.getValue());
            if (result == PuzzleStatus.SOLVED) {
                showMessage("Σωστό!", NotificationVariant.LUMO_SUCCESS);
                answerField.setEnabled(false);
                submitButton.setEnabled(false);
                showSolved();
            } else {
                showMessage("Δοκίμασε ξανά", NotificationVariant.LUMO_ERROR);
            }
        } catch (StageLockedException ex) {
            showMessage("Αυτή η διαδρομή είναι ακόμα κλειδωμένη.", NotificationVariant.LUMO_ERROR);
        }
    }

    private void showSequencePuzzle(PuzzleDefinition puzzle, Long teamId) {
        add(new Paragraph(puzzle.question()));
        if (puzzleService.status(teamId, puzzle.id()) == PuzzleStatus.SOLVED) {
            showSolved();
            return;
        }
        add(new SequencePuzzlePanel(puzzle.safeSteps(), order -> submitOrder(puzzle, teamId, order)));
    }

    private boolean submitOrder(PuzzleDefinition puzzle, Long teamId, String order) {
        if (puzzleService.status(teamId, puzzle.id()) == PuzzleStatus.SOLVED) {
            showMessage("Ο γρίφος λύθηκε μόλις από άλλο μέλος της ομάδας.", NotificationVariant.LUMO_CONTRAST);
            showSolved();
            return true;
        }
        try {
            String username = currentTeamService.currentUser().map(User::getUsername).orElse(null);
            if (puzzleService.submit(teamId, username, puzzle.id(), order) == PuzzleStatus.SOLVED) {
                showMessage("Σωστό!", NotificationVariant.LUMO_SUCCESS);
                showSolved();
                return true;
            }
            showMessage("Η σειρά δεν είναι σωστή. Ξεκίνα από την αρχή.", NotificationVariant.LUMO_ERROR);
        } catch (StageLockedException ex) {
            showMessage("Αυτή η διαδρομή είναι ακόμα κλειδωμένη.", NotificationVariant.LUMO_ERROR);
        }
        return false;
    }

    private void showSolved() {
        add(new Paragraph("Η ομάδα σου έχει λύσει αυτόν τον γρίφο. Το στοιχείο του είναι στο ημερολόγιο."));
        add(new Button("Δες το ημερολόγιο", e -> UI.getCurrent().navigate(EvidenceView.class)));
        if (missionId != null) {
            add(new Button("Πίσω στην αποστολή", e -> UI.getCurrent().navigate(MissionView.class, missionId)));
        }
    }

    private static void showMessage(String text, NotificationVariant variant) {
        Notification notification = Notification.show(text, 3000, Notification.Position.MIDDLE);
        notification.addThemeVariants(variant);
    }
}