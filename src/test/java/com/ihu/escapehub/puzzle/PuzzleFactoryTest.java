package com.ihu.escapehub.puzzle;

import com.ihu.escapehub.mission.PuzzleDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PuzzleFactoryTest {

    private final PuzzleFactory factory = new PuzzleFactory();

    @Test
    void nullDefinitionThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> factory.create(null));
    }

    @Test
    void nullTypeThrowsException() {
        PuzzleDefinition definition = new PuzzleDefinition("p1", null, "Ερώτηση;", "Απάντηση", "ev_1");
        assertThrows(IllegalArgumentException.class, () -> factory.create(definition));
    }

    @Test
    void textTypeWithSpacesAndUppercaseCreatesTextAnswerPuzzle() {
        PuzzleDefinition definition = new PuzzleDefinition("p1", " TEXT ", "Ερώτηση;", "Bram Stoker", "ev_1");

        Puzzle puzzle = factory.create(definition);

        assertInstanceOf(TextAnswerPuzzle.class, puzzle);
        assertTrue(puzzle.isCorrect("bram stoker"));
    }

    @Test
    void unknownTypeThrowsException() {
        PuzzleDefinition definition = new PuzzleDefinition("p1", "image", "Ερώτηση;", "Απάντηση", "ev_1");
        assertThrows(IllegalArgumentException.class, () -> factory.create(definition));
    }

    @Test
    void coopTypeCreatesCoopPuzzleWithPiecesAndMinPlayers() {
        PuzzleDefinition definition = new PuzzleDefinition("C1", "coop", "Ερώτηση;", "NIGHT", "word-c-night",
                null, 2, List.of("message", "key"), null, null);

        Puzzle puzzle = factory.create(definition);

        CoopPuzzle coop = assertInstanceOf(CoopPuzzle.class, puzzle);
        assertEquals(2, coop.minPlayers());
        assertEquals(List.of("message", "key"), coop.pieceIds());
        assertTrue(coop.isCorrect("night"));
    }

    @Test
    void coopTypeWithoutPiecesThrowsException() {
        PuzzleDefinition definition = new PuzzleDefinition("C1", "coop", "Ερώτηση;", "NIGHT", "word-c-night");

        assertThrows(IllegalArgumentException.class, () -> factory.create(definition));
    }

    @Test
    void sequenceTypeCreatesSequencePuzzleWithSteps() {
        PuzzleDefinition definition = new PuzzleDefinition("B1", "sequence", "Ερώτηση;", "2,1", "word-b-raven",
                List.of("πρώτο", "δεύτερο"), null, null, null, null);

        Puzzle puzzle = factory.create(definition);

        SequencePuzzle sequence = assertInstanceOf(SequencePuzzle.class, puzzle);
        assertEquals(List.of("πρώτο", "δεύτερο"), sequence.steps());
        assertTrue(sequence.isCorrect("2,1"));
        assertFalse(sequence.isCorrect("1,2"));
    }

    @Test
    void sequenceTypeWithoutStepsThrowsException() {
        PuzzleDefinition definition = new PuzzleDefinition("B1", "sequence", "Ερώτηση;", "1,2", "word-b-raven");

        assertThrows(IllegalArgumentException.class, () -> factory.create(definition));
    }
    @Test
    void dataPuzzleAcceptsAlternativeAnswers() {
        PuzzleDefinition definition = new PuzzleDefinition("A2", "data", "Ερώτηση;", "Dublin", "city-dublin",
                null, null, null, null, List.of("Δουβλίνο"));

        Puzzle puzzle = factory.create(definition);

        assertTrue(puzzle.isCorrect("Dublin"));
        assertTrue(puzzle.isCorrect("ΔΟΥΒΛΙΝΟ"));
        assertFalse(puzzle.isCorrect("Λονδίνο"));
    }

    @Test
    void textPuzzleAcceptsAlternativeAnswers() {
        PuzzleDefinition definition = new PuzzleDefinition("F1", "text", "Ερώτηση;", "1897-DUBLIN-RAVEN-NIGHT",
                "vault-opened", null, null, null, null, List.of("1897-ΔΟΥΒΛΙΝΟ-RAVEN-NIGHT"));

        Puzzle puzzle = factory.create(definition);

        assertTrue(puzzle.isCorrect("1897-dublin-raven-night"));
        assertTrue(puzzle.isCorrect("1897-Δουβλίνο-Raven-Night"));
        assertFalse(puzzle.isCorrect("1897-LONDON-RAVEN-NIGHT"));
    }
}
