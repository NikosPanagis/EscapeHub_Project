package com.ihu.escapehub.mission;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MissionDataTest {

    @Test
    void everyEvidenceHasLabelAndTextAndNoLabelGivesAwayTheAnswer() throws IOException {
        MissionLoader loader = new MissionLoader(new ObjectMapper());
        assertFalse(loader.findAll().isEmpty());

        for (MissionDefinition mission : loader.findAll()) {
            for (PathDefinition path : mission.paths()) {
                for (String key : path.safeRequires()) {
                    describedIn(mission, key);
                }
                for (PuzzleDefinition puzzle : path.puzzles()) {
                    for (String key : puzzle.safeRequires()) {
                        describedIn(mission, key);
                    }
                    String label = describedIn(mission, puzzle.evidenceKey()).label().toLowerCase(Locale.ROOT);
                    for (String answer : answersOf(puzzle)) {
                        assertFalse(label.contains(answer.toLowerCase(Locale.ROOT)),
                                mission.id() + "/" + puzzle.id() + ": το label δείχνει την απάντηση");
                    }
                }
            }
        }
    }

    private static EvidenceDefinition describedIn(MissionDefinition mission, String key) {
        EvidenceDefinition evidence = mission.safeEvidence().get(key);
        assertNotNull(evidence, mission.id() + ": λείπει το στοιχείο " + key);
        assertFalse(evidence.label() == null || evidence.label().isBlank(), mission.id() + ": κενό label για " + key);
        assertFalse(evidence.text() == null || evidence.text().isBlank(), mission.id() + ": κενό text για " + key);
        assertFalse(evidence.label().contains(key), mission.id() + ": το label δείχνει το κλειδί " + key);
        return evidence;
    }

    private static List<String> answersOf(PuzzleDefinition puzzle) {
        List<String> answers = new ArrayList<>(puzzle.safeAcceptedAnswers());
        answers.add(puzzle.correctAnswer());
        return answers;
    }
}
