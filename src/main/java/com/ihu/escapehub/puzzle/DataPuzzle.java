package com.ihu.escapehub.puzzle;

import com.ihu.escapehub.source.DataSource;

public class DataPuzzle implements Puzzle {

    private final String id;
    private final String question;
    private final String correctAnswer;
    private final DataSource dataSource;

    public DataPuzzle(String id, String question, String correctAnswer, DataSource dataSource) {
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
        if (answer == null || answer.isBlank()) {
            return false;
        }
        return correctAnswer.trim().equalsIgnoreCase(answer.trim());
    }

    public boolean hasDataSource() {
        return dataSource != null;
    }
}