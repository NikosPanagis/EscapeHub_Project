package com.ihu.escapehub.ui;

import com.ihu.escapehub.mission.PuzzleDefinition;
import com.ihu.escapehub.puzzle.ContributionResult;
import com.ihu.escapehub.puzzle.PuzzleService;
import com.ihu.escapehub.puzzle.PuzzleStatus;
import com.vaadin.flow.component.button.Button;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test της οθόνης συνεργασίας: το PuzzleService είναι mock,
 * οπότε ελέγχουμε μόνο τι δείχνει η οθόνη για κάθε απάντηση του service.
 */
@ExtendWith(MockitoExtension.class)
class CoopPuzzlePanelTest {

    private static final Long TEAM_ID = 1L;
    private static final String MESSAGE_PIECE = "QLJKW";
    private static final PuzzleDefinition C1 = new PuzzleDefinition("C1", "coop", "Ποια λέξη βγαίνει;", "NIGHT",
            "word-c-night", null, 2, List.of(MESSAGE_PIECE, "κάθε γράμμα μετακινήθηκε 3 θέσεις μπροστά"), null,null);

    @Mock PuzzleService puzzleService;

    private final AtomicBoolean solvedCallback = new AtomicBoolean(false);

    private CoopPuzzlePanel panelFor(String username) {
        return new CoopPuzzlePanel(puzzleService, C1, TEAM_ID, username, () -> solvedCallback.set(true));
    }

    @Test
    @DisplayName("Ένα κουμπί για κάθε κομμάτι και πρόοδος 0 από 2 στην αρχή")
    void showsOneButtonPerPiece() {
        when(puzzleService.contributors(TEAM_ID, "C1")).thenReturn(List.of());

        CoopPuzzlePanel panel = panelFor("alice");

        assertEquals(2, panel.pieceButtons.size());
        assertEquals("Δίνω: QLJKW", panel.pieceButtons.getFirst().getText());
        assertEquals("0 από 2", panel.progressText.getText());
        assertTrue(panel.pieceButtons.stream().allMatch(Button::isEnabled));
    }

    @Test
    @DisplayName("Όποιος έδωσε ήδη κομμάτι δεν μπορεί να δώσει δεύτερο")
    void playerWhoAlreadyGaveSeesButtonsDisabled() {
        when(puzzleService.contributors(TEAM_ID, "C1")).thenReturn(List.of("alice"));

        CoopPuzzlePanel panel = panelFor("alice");

        assertEquals("1 από 2", panel.progressText.getText());
        assertTrue(panel.contributorsText.getText().contains("alice"));
        assertTrue(panel.pieceButtons.stream().noneMatch(Button::isEnabled));
    }

    @Test
    @DisplayName("Άλλο μέλος βλέπει ποιος έδωσε και μπορεί να δώσει το δικό του")
    void otherPlayerCanStillGive() {
        when(puzzleService.contributors(TEAM_ID, "C1")).thenReturn(List.of("alice"));

        CoopPuzzlePanel panel = panelFor("bob");

        assertTrue(panel.contributorsText.getText().contains("alice"));
        assertTrue(panel.pieceButtons.stream().allMatch(Button::isEnabled));
    }

    @Test
    @DisplayName("Πάτημα κομματιού → καλείται το service, μήνυμα και ανανέωση της προόδου")
    void givingAPieceUpdatesTheScreen() {
        when(puzzleService.contributors(TEAM_ID, "C1")).thenReturn(List.of(), List.of("alice"));
        when(puzzleService.contribute(TEAM_ID, "alice", "C1", MESSAGE_PIECE)).thenReturn(ContributionResult.ACCEPTED);
        CoopPuzzlePanel panel = panelFor("alice");

        panel.pieceButtons.getFirst().click();

        assertEquals(CoopPuzzlePanel.messageFor(ContributionResult.ACCEPTED), panel.message.getText());
        assertEquals("1 από 2", panel.progressText.getText());
        assertTrue(panel.pieceButtons.stream().noneMatch(Button::isEnabled));
    }

    @Test
    @DisplayName("Απάντηση πριν δοθούν όλα τα κομμάτια → μήνυμα αναμονής, όχι «λάθος»")
    void answerBeforeTeamIsReadyShowsWaitingMessage() {
        when(puzzleService.contributors(TEAM_ID, "C1")).thenReturn(List.of("alice"));
        when(puzzleService.submit(TEAM_ID, "alice", "C1", "NIGHT")).thenReturn(PuzzleStatus.WAITING_FOR_TEAM);
        CoopPuzzlePanel panel = panelFor("alice");

        panel.answerField.setValue("NIGHT");
        panel.submitButton.click();

        assertEquals(CoopPuzzlePanel.WAITING_TEXT, panel.message.getText());
        assertFalse(solvedCallback.get());
        assertTrue(panel.submitButton.isEnabled());
    }

    @Test
    @DisplayName("Λάθος απάντηση → «Δοκίμασε ξανά»")
    void wrongAnswer() {
        when(puzzleService.contributors(TEAM_ID, "C1")).thenReturn(List.of("alice", "bob"));
        when(puzzleService.submit(TEAM_ID, "bob", "C1", "DAY")).thenReturn(PuzzleStatus.UNSOLVED);
        CoopPuzzlePanel panel = panelFor("bob");

        panel.answerField.setValue("DAY");
        panel.submitButton.click();

        assertEquals(CoopPuzzlePanel.WRONG_TEXT, panel.message.getText());
        assertFalse(solvedCallback.get());
    }

    @Test
    @DisplayName("Σωστή απάντηση μετά από δύο μέλη → λύθηκε και η οθόνη κλειδώνει")
    void correctAnswerSolvesAndLocksPanel() {
        when(puzzleService.contributors(TEAM_ID, "C1")).thenReturn(List.of("alice", "bob"));
        when(puzzleService.submit(TEAM_ID, "bob", "C1", "night")).thenReturn(PuzzleStatus.SOLVED);
        CoopPuzzlePanel panel = panelFor("bob");

        panel.answerField.setValue("night");
        panel.submitButton.click();

        assertEquals(CoopPuzzlePanel.SOLVED_TEXT, panel.message.getText());
        assertTrue(solvedCallback.get());
        assertFalse(panel.submitButton.isEnabled());
        assertFalse(panel.answerField.isEnabled());
    }

    @Test
    @DisplayName("Η οθόνη δεν δίνει κομμάτι χωρίς πάτημα")
    void constructingThePanelDoesNotContribute() {
        when(puzzleService.contributors(TEAM_ID, "C1")).thenReturn(List.of());

        panelFor("alice");

        verify(puzzleService, never()).contribute(TEAM_ID, "alice", "C1", MESSAGE_PIECE);
    }

    @Test
    @DisplayName("Κάθε αποτέλεσμα συμβολής έχει δικό του μήνυμα")
    void everyContributionResultHasAMessage() {
        for (ContributionResult result : ContributionResult.values()) {
            assertFalse(CoopPuzzlePanel.messageFor(result).isBlank(), result.name());
        }
    }
}
