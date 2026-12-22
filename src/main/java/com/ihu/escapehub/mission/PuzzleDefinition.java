package com.ihu.escapehub.mission;

import java.util.List;

public record PuzzleDefinition(
        String id,
        String type,
        String question,
        String correctAnswer,
        String evidenceKey,
        List<String> steps,
        Integer minPlayers,
        List<String> pieces,
        List<String> requires,
        List<String> acceptedAnswers
) {

    public PuzzleDefinition(String id, String type, String question, String correctAnswer, String evidenceKey) {
        this(id, type, question, correctAnswer, evidenceKey, null, null, null, null, null);
    }

    public List<String> safeSteps() {
        return steps == null ? List.of() : steps;
    }

    public List<String> safePieces() {
        return pieces == null ? List.of() : pieces;
    }

    public List<String> safeRequires() {
        return requires == null ? List.of() : requires;
    }

    public List<String> safeAcceptedAnswers() {
        return acceptedAnswers == null ? List.of() : acceptedAnswers;
    }
}