package com.ihu.escapehub.puzzle;

import java.util.List;

public class TextAnswerPuzzle implements Puzzle {

    private final String id;
    private final String correctAnswer;
    private final List<String> acceptedAnswers;

    public TextAnswerPuzzle(String id, String correctAnswer) {
        this(id, correctAnswer, List.of());
    }

    public TextAnswerPuzzle(String id, String correctAnswer, List<String> acceptedAnswers) {
        this.id = id;
        this.correctAnswer = correctAnswer;
        this.acceptedAnswers = acceptedAnswers == null ? List.of() : List.copyOf(acceptedAnswers);
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public boolean isCorrect(String answer) {
        String normalizedAnswer = AnswerNormalizer.normalize(answer);
        if (normalizedAnswer.isEmpty()) {
            return false;
        }
        if (correctAnswer != null && normalizedAnswer.equals(AnswerNormalizer.normalize(correctAnswer))) {
            return true;
        }
        return acceptedAnswers.stream()
                .filter(alt -> alt != null)
                .anyMatch(alt -> normalizedAnswer.equals(AnswerNormalizer.normalize(alt)));
    }
}