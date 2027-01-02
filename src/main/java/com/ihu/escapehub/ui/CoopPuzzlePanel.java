package com.ihu.escapehub.ui;

import com.ihu.escapehub.mission.PuzzleDefinition;
import com.ihu.escapehub.puzzle.ContributionResult;
import com.ihu.escapehub.puzzle.PuzzleService;
import com.ihu.escapehub.puzzle.PuzzleStatus;
import com.ihu.escapehub.unlock.StageLockedException;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextField;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;

/**
 - Οθόνη του γρίφου συνεργασίας (τύπος "coop").
 - Κάθε μέλος δίνει ένα κομμάτι και μετά η ομάδα δίνει την απάντηση.
 - Η οθόνη δεν αποφασίζει τίποτα: ρωτάει το PuzzleService και δείχνει το αποτέλεσμα.
 */
public class CoopPuzzlePanel extends VerticalLayout {

    static final String SOLVED_TEXT = "Λύθηκε! Το στοιχείο μπήκε στο ημερολόγιο.";
    static final String WAITING_TEXT = "Πρώτα πρέπει να δοθούν όλα τα κομμάτια από διαφορετικά μέλη της ομάδας.";
    static final String WRONG_TEXT = "Δοκίμασε ξανά.";
    static final String LOCKED_TEXT = "Αυτή η διαδρομή είναι ακόμα κλειδωμένη.";

    private final PuzzleService puzzleService;
    private final PuzzleDefinition puzzle;
    private final Long teamId;
    private final String username;
    private final Runnable onSolved;
    private final CoopBroadcaster broadcaster;
    private Runnable unregister;

    // Πεδία ορατά στο πακέτο, για να τα ελέγχει το CoopPuzzlePanelTest.
    final List<Button> pieceButtons = new ArrayList<>();
    final Span contributorsText = new Span();
    final ProgressBar progressBar = new ProgressBar();
    final Span progressText = new Span();
    final Button refreshButton = new Button("Ανανέωση");
    final TextField answerField = new TextField("Η απάντηση της ομάδας");
    final Button submitButton = new Button("Απάντηση");
    final Paragraph message = new Paragraph();

    public CoopPuzzlePanel(PuzzleService puzzleService, PuzzleDefinition puzzle,
                           Long teamId, String username, Runnable onSolved) {
        this(puzzleService, puzzle, teamId, username, onSolved, null);
    }

    public CoopPuzzlePanel(PuzzleService puzzleService, PuzzleDefinition puzzle,
                           Long teamId, String username, Runnable onSolved, CoopBroadcaster broadcaster) {
        this.puzzleService = puzzleService;
        this.puzzle = puzzle;
        this.teamId = teamId;
        this.username = username;
        this.onSolved = onSolved;
        this.broadcaster = broadcaster;
        setPadding(false);

        add(new Paragraph("Γρίφος συνεργασίας: κάθε μέλος δίνει ένα κομμάτι. Χρειάζονται "
                + requiredPieces() + " κομμάτια από διαφορετικά μέλη της ομάδας."));

        HorizontalLayout pieces = new HorizontalLayout();
        pieces.setWrap(true);
        for (String piece : puzzle.safePieces()) {
            Button pieceButton = new Button("Δίνω: " + piece, e -> contribute(piece));
            pieceButtons.add(pieceButton);
            pieces.add(pieceButton);
        }

        progressBar.setMin(0);
        progressBar.setMax(requiredPieces());
        refreshButton.addClickListener(e -> refresh());

        answerField.setWidthFull();
        submitButton.addClickListener(e -> submit());
        submitButton.addClickShortcut(Key.ENTER);

        add(pieces, contributorsText, progressBar, progressText, refreshButton, answerField, submitButton, message);
        refresh();
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        if (broadcaster != null) {
            UI ui = attachEvent.getUI();
            unregister = broadcaster.register(teamId, puzzle.id(), () -> ui.access(this::refresh));
        }
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        if (unregister != null) {
            unregister.run();
            unregister = null;
        }
        super.onDetach(detachEvent);
    }

    /** Ξαναδιαβάζει ποιοι έχουν δώσει κομμάτι. Καλείται στην αρχή, μετά από κάθε κομμάτι, με το «Ανανέωση» ή από Server Push. */
    final void refresh() {
        List<String> contributors = puzzleService.contributors(teamId, puzzle.id());
        int given = Math.min(contributors.size(), requiredPieces());

        contributorsText.setText(contributors.isEmpty()
                ? "Κανείς δεν έχει δώσει ακόμα κομμάτι."
                : "Έχουν δώσει κομμάτι: " + String.join(", ", contributors));
        progressBar.setValue(given);
        progressText.setText(given + " από " + requiredPieces());

        boolean alreadyGave = username != null && contributors.contains(username);
        pieceButtons.forEach(button -> button.setEnabled(!alreadyGave));
    }

    private void contribute(String piece) {
        try {
            ContributionResult result = puzzleService.contribute(teamId, username, puzzle.id(), piece);
            message.setText(messageFor(result));
            if (result == ContributionResult.ACCEPTED && broadcaster != null) {
                broadcaster.broadcast(teamId, puzzle.id());
            }
        } catch (StageLockedException ex) {
            message.setText(LOCKED_TEXT);
        } catch (AccessDeniedException ex) {
            message.setText("Δεν είσαι μέλος αυτής της ομάδας.");
        } catch (IllegalArgumentException ex) {
            message.setText(ex.getMessage());
        }
        refresh();
    }

    private void submit() {
        try {
            PuzzleStatus status = puzzleService.submit(teamId, username, puzzle.id(), answerField.getValue());
            switch (status) {
                case SOLVED -> {
                    message.setText(SOLVED_TEXT);
                    lock();
                    onSolved.run();
                    if (broadcaster != null) {
                        broadcaster.broadcast(teamId, puzzle.id());
                    }
                }
                case WAITING_FOR_TEAM -> message.setText(WAITING_TEXT);
                case UNSOLVED -> message.setText(WRONG_TEXT);
            }
        } catch (StageLockedException ex) {
            message.setText(LOCKED_TEXT);
        }
    }

    private void lock() {
        pieceButtons.forEach(button -> button.setEnabled(false));
        answerField.setEnabled(false);
        submitButton.setEnabled(false);
        refreshButton.setEnabled(false);
    }

    /** Κάθε κομμάτι το δίνει διαφορετικό μέλος, άρα χρειάζονται τόσοι παίκτες όσα κομμάτια. */
    private int requiredPieces() {
        return Math.max(1, puzzle.safePieces().size());
    }

    static String messageFor(ContributionResult result) {
        return switch (result) {
            case ACCEPTED -> "Το κομμάτι σου καταχωρήθηκε.";
            case ALREADY_CONTRIBUTED -> "Έχεις ήδη συμβάλει, χρειάζεται άλλο μέλος της ομάδας.";
            case PIECE_TAKEN -> "Αυτό το κομμάτι το έδωσε ήδη άλλο μέλος. Δώσε το άλλο.";
            case UNKNOWN_PIECE -> "Αυτό το κομμάτι δεν ανήκει στον γρίφο.";
        };
    }
}