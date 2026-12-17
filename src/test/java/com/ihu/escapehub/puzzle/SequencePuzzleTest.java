package com.ihu.escapehub.puzzle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SequencePuzzleTest {

    private static final List<String> STEPS = List.of(
            "14 Αυγούστου 1890 · γράμμα V",
            "28 Αυγούστου 1890 · γράμμα N",
            "3 Αυγούστου 1890 · γράμμα R",
            "21 Αυγούστου 1890 · γράμμα E",
            "9 Αυγούστου 1890 · γράμμα A");

    private final SequencePuzzle puzzle = new SequencePuzzle("B1", STEPS, "3,5,1,4,2");

    @Test
    void acceptsCorrectOrderWithCommasOrSpaces() {
        assertTrue(puzzle.isCorrect("3,5,1,4,2"));
        assertTrue(puzzle.isCorrect(" 3, 5, 1, 4, 2 "));
        assertTrue(puzzle.isCorrect("3 5 1 4 2"));
    }

    @Test
    void rejectsWrongOrder() {
        assertFalse(puzzle.isCorrect("1,2,3,4,5"));
        assertFalse(puzzle.isCorrect("3,5,1,2,4"));
    }

    @Test
    void rejectsShortGarbageAndEmptyAnswers() {
        assertFalse(puzzle.isCorrect("3,5,1,4"));
        assertFalse(puzzle.isCorrect("3,5,1,4,2,6"));
        assertFalse(puzzle.isCorrect("RAVEN"));
        assertFalse(puzzle.isCorrect(""));
        assertFalse(puzzle.isCorrect(null));
    }

    @Test
    void keepsIdAndSteps() {
        assertEquals("B1", puzzle.id());
        assertEquals(STEPS, puzzle.steps());
    }

    @Test
    void rejectsMissingIdOrSteps() {
        assertThrows(IllegalArgumentException.class, () -> new SequencePuzzle(" ", STEPS, "3,5,1,4,2"));
        assertThrows(IllegalArgumentException.class, () -> new SequencePuzzle("B1", null, "1"));
        assertThrows(IllegalArgumentException.class, () -> new SequencePuzzle("B1", List.of(), ""));
        assertThrows(IllegalArgumentException.class, () -> new SequencePuzzle("B1", List.of("α", " "), "1,2"));
    }

    @Test
    void rejectsCorrectOrderThatIsNotEveryStepOnce() {
        assertThrows(IllegalArgumentException.class, () -> new SequencePuzzle("B1", STEPS, "1,2,3,4"));
        assertThrows(IllegalArgumentException.class, () -> new SequencePuzzle("B1", STEPS, "1,1,2,3,4"));
        assertThrows(IllegalArgumentException.class, () -> new SequencePuzzle("B1", STEPS, "0,1,2,3,4"));
        assertThrows(IllegalArgumentException.class, () -> new SequencePuzzle("B1", STEPS, "2,3,4,5,6"));
        assertThrows(IllegalArgumentException.class, () -> new SequencePuzzle("B1", STEPS, null));
    }
}
