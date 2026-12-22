package com.ihu.escapehub.mission;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PuzzleDefinitionTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void puzzleWithoutNewFieldsStillLoads() {
        PuzzleDefinition puzzle = mapper.readValue("""
                {"id": "A1", "type": "text", "question": "Ερώτηση;", "correctAnswer": "1897", "evidenceKey": "year"}
                """, PuzzleDefinition.class);

        assertEquals("A1", puzzle.id());
        assertEquals("1897", puzzle.correctAnswer());
        assertTrue(puzzle.safeSteps().isEmpty());
        assertTrue(puzzle.safePieces().isEmpty());
        assertTrue(puzzle.safeRequires().isEmpty());
        assertNull(puzzle.minPlayers());
        assertTrue(puzzle.safeAcceptedAnswers().isEmpty());
    }

    @Test
    void newFieldsAreReadFromJson() {
        PuzzleDefinition puzzle = mapper.readValue("""
                {"id": "C1", "type": "coop", "question": "Ερώτηση;", "correctAnswer": "NIGHT",
                 "evidenceKey": "word-c-night", "steps": ["s1", "s2"], "minPlayers": 2,
                 "pieces": ["message", "key"], "requires": ["year-1897-stoker"]}
                """, PuzzleDefinition.class);

        assertEquals(List.of("s1", "s2"), puzzle.safeSteps());
        assertEquals(2, puzzle.minPlayers());
        assertEquals(List.of("message", "key"), puzzle.safePieces());
        assertEquals(List.of("year-1897-stoker"), puzzle.safeRequires());
    }

    @Test
    void shortConstructorLeavesNewFieldsEmpty() {
        PuzzleDefinition puzzle = new PuzzleDefinition("B1", "text", "Ερώτηση;", "RAVEN", "word-b-raven");

        assertTrue(puzzle.safeSteps().isEmpty());
        assertTrue(puzzle.safePieces().isEmpty());
        assertTrue(puzzle.safeRequires().isEmpty());
        assertNull(puzzle.minPlayers());
    }
    @Test
    void acceptedAnswersAreReadFromJson() {
        PuzzleDefinition puzzle = mapper.readValue("""
             {"id": "A2", "type": "data", "question": "Ερώτηση;", "correctAnswer": "Dublin",
              "evidenceKey": "city-dublin", "acceptedAnswers": ["Δουβλίνο"]}
             """, PuzzleDefinition.class);

        assertEquals(List.of("Δουβλίνο"), puzzle.safeAcceptedAnswers());
    }
}