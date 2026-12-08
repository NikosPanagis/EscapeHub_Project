package com.ihu.escapehub.puzzle;

import com.ihu.escapehub.mission.PuzzleDefinition;
import com.ihu.escapehub.source.DataSource;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;

class DataPuzzleTest {

    @Test
    void returnsTrueForCorrectAnswerIgnoringCaseAndSpaces() {
        DataSource mockSource = Mockito.mock(DataSource.class);
        DataPuzzle puzzle = new DataPuzzle(
                "A3",
                "Βρες στο Wikidata σε ποια συνοικία του Δουβλίνου γεννήθηκε ο Bram Stoker.",
                "Clontarf",
                mockSource
        );

        assertEquals("A3", puzzle.id());
        assertTrue(puzzle.hasDataSource());
        assertTrue(puzzle.isCorrect("Clontarf"));
        assertTrue(puzzle.isCorrect("  clontarf  "));
    }
    @Test
    void returnsQuestionAndHandlesNullDataSource() {
        DataPuzzle puzzle = new DataPuzzle("A1", "Ποια είναι η ερώτηση;", "Clontarf", null);

        assertEquals("Ποια είναι η ερώτηση;", puzzle.question());
        assertFalse(puzzle.hasDataSource());
    }

    @Test
    void throwsExceptionWhenIdIsNullOrBlank() {
        DataSource mockSource = Mockito.mock(DataSource.class);

        assertThrows(IllegalArgumentException.class,
                () -> new DataPuzzle(null, "Ερώτηση", "Clontarf", mockSource));
        assertThrows(IllegalArgumentException.class,
                () -> new DataPuzzle("   ", "Ερώτηση", "Clontarf", mockSource));
    }

    @Test
    void throwsExceptionWhenCorrectAnswerIsNullOrBlank() {
        DataSource mockSource = Mockito.mock(DataSource.class);

        assertThrows(IllegalArgumentException.class,
                () -> new DataPuzzle("A1", "Ερώτηση", null, mockSource));
        assertThrows(IllegalArgumentException.class,
                () -> new DataPuzzle("A1", "Ερώτηση", "", mockSource));
    }
    @Test
    void returnsFalseForWrongAnswer() {
        DataSource mockSource = Mockito.mock(DataSource.class);
        DataPuzzle puzzle = new DataPuzzle("A3", "Ερώτηση", "Clontarf", mockSource);

        assertFalse(puzzle.isCorrect("Dublin"));
    }

    @Test
    void returnsFalseForNullOrBlankAnswer() {
        DataSource mockSource = Mockito.mock(DataSource.class);
        DataPuzzle puzzle = new DataPuzzle("A3", "Ερώτηση", "Clontarf", mockSource);

        assertFalse(puzzle.isCorrect(null));
        assertFalse(puzzle.isCorrect(""));
        assertFalse(puzzle.isCorrect("   "));
    }

    @Test
    void factoryCreatesDataPuzzleForTypeData() {
        PuzzleFactory factory = new PuzzleFactory();
        PuzzleDefinition definition = new PuzzleDefinition(
                "A3",
                "data",
                "Ερώτηση",
                "Clontarf",
                "district-clontarf"
        );

        Puzzle created = factory.create(definition);

        assertInstanceOf(DataPuzzle.class, created);
        assertTrue(created.isCorrect("Clontarf"));
    }
}