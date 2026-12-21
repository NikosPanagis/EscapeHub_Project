package com.ihu.escapehub.puzzle;

import com.ihu.escapehub.source.DataSource;

import java.util.List;

public class DataPuzzle implements Puzzle {

    private final String id;
    private final String question;
    private final String correctAnswer;
    private final DataSource dataSource;
    private final List<String> acceptedAnswers;

    public DataPuzzle(String id, String question, String correctAnswer, DataSource dataSource) {
        this(id, question, correctAnswer, dataSource, List.of());
    }

    public DataPuzzle(String id, String question, String correctAnswer, DataSource dataSource, List<String> acceptedAnswers) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Το id του γρίφου δεν μπορεί να είναι κενό");
        }
        if (correctAnswer == null || correctAnswer.isBlank()) {
            throw new IllegalArgumentException("Η σωστή απάντηση δεν μπορεί να είναι κενή");
        }
        this.id = id;
        this.question = question;
        this.correctAnswer = correctAnswer;
        this.dataSource = dataSource;
        this.acceptedAnswers = acceptedAnswers == null ? List.of() : List.copyOf(acceptedAnswers);
    }

    @Override
    public String id() {
        return id;
    }

    public String question() {
        return question;
    }

    @Override
    public boolean isCorrect(String answer) {
        String normalizedAnswer = AnswerNormalizer.normalize(answer);
        if (normalizedAnswer.isEmpty()) {
            return false;
        }
        if (normalizedAnswer.equals(AnswerNormalizer.normalize(correctAnswer))) {
            return true;
        }
        return acceptedAnswers.stream()
                .filter(alt -> alt != null)
                .anyMatch(alt -> normalizedAnswer.equals(AnswerNormalizer.normalize(alt)));
    }

    public boolean hasDataSource() {
        return dataSource != null;
    }
}