package com.ihu.escapehub.puzzle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class CoopPuzzleTest {

    private static final List<String> PIECES = List.of("message", "key");

    private final CoopPuzzle puzzle = new CoopPuzzle("C1", "NIGHT", 2, PIECES);

    private static CoopContribution contribution(String pieceId, String username) {
        return new CoopContribution(1L, "C1", pieceId, username, LocalDateTime.now());
    }

    @Test
    void acceptsCorrectAnswerIgnoringCaseAndSpaces() {
        assertTrue(puzzle.isCorrect("  night "));
        assertFalse(puzzle.isCorrect("QLJKW"));
    }

    @Test
    void readyWhenTwoDifferentPlayersGaveAllPieces() {
        assertTrue(puzzle.isReady(List.of(
                contribution("message", "alice"),
                contribution("key", "bob"))));
    }

    @Test
    void notReadyWithOnlyOnePiece() {
        assertFalse(puzzle.isReady(List.of(contribution("message", "alice"))));
    }

    @Test
    void notReadyWhenSamePlayerGaveBothPieces() {
        // The database prevents this, but the rule must hold on its own too.
        assertFalse(puzzle.isReady(List.of(
                contribution("message", "alice"),
                contribution("key", "alice"))));
    }

    @Test
    void notReadyWithNoContributions() {
        assertFalse(puzzle.isReady(List.of()));
        assertFalse(puzzle.isReady(null));
    }

    @Test
    void knowsWhichPiecesBelongToIt() {
        assertTrue(puzzle.hasPiece("key"));
        assertFalse(puzzle.hasPiece("answer"));
        assertFalse(puzzle.hasPiece(null));
    }

    @Test
    void defaultsToTwoPlayersWhenMinPlayersIsMissing() {
        assertEquals(2, new CoopPuzzle("C1", "NIGHT", null, PIECES).minPlayers());
    }

    @Test
    void rejectsLessThanTwoPlayers() {
        assertThrows(IllegalArgumentException.class, () -> new CoopPuzzle("C1", "NIGHT", 1, PIECES));
    }

    @Test
    void rejectsFewerPiecesThanPlayers() {
        assertThrows(IllegalArgumentException.class,
                () -> new CoopPuzzle("C1", "NIGHT", 3, PIECES));
    }

    @Test
    void rejectsDuplicatePieces() {
        assertThrows(IllegalArgumentException.class,
                () -> new CoopPuzzle("C1", "NIGHT", 2, List.of("key", "key")));
    }

    @Test
    void rejectsMissingId() {
        assertThrows(IllegalArgumentException.class, () -> new CoopPuzzle(null, "NIGHT", 2, PIECES));
        assertThrows(IllegalArgumentException.class, () -> new CoopPuzzle("  ", "NIGHT", 2, PIECES));
    }

    @Test
    void rejectsBlankPiece() {
        assertThrows(IllegalArgumentException.class,
                () -> new CoopPuzzle("C1", "NIGHT", 2, Arrays.asList("key", null)));
        assertThrows(IllegalArgumentException.class,
                () -> new CoopPuzzle("C1", "NIGHT", 2, List.of("key", " ")));
    }
}
