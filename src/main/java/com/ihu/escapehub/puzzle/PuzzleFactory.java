package com.ihu.escapehub.puzzle;

import com.ihu.escapehub.mission.PuzzleDefinition;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class PuzzleFactory {

    public Puzzle create(PuzzleDefinition definition) {
        if (definition == null || definition.type() == null) {
            throw new IllegalArgumentException("Ο ορισμός ή ο τύπος του γρίφου δεν μπορεί να είναι κενός");
        }

        return switch (definition.type().trim().toLowerCase(Locale.ROOT)) {
            case "text" -> new TextAnswerPuzzle(
                    definition.id(),
                    definition.correctAnswer(),
                    definition.safeAcceptedAnswers()
            );
            case "data" -> new DataPuzzle(
                    definition.id(),
                    definition.question(),
                    definition.correctAnswer(),
                    null,
                    definition.safeAcceptedAnswers()
            );
            case "sequence" -> new SequencePuzzle(
                    definition.id(),
                    definition.safeSteps(),
                    definition.correctAnswer()
            );
            case "coop" -> new CoopPuzzle(
                    definition.id(),
                    definition.correctAnswer(),
                    definition.minPlayers(),
                    definition.safePieces()
            );
            default -> throw new IllegalArgumentException("Άγνωστος τύπος γρίφου: " + definition.type());
        };
    }
}