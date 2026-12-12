package com.ihu.escapehub.puzzle;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Cooperative puzzle: each player contributes at most one piece, and the answer
 * is accepted only when every piece is in and at least {@code minPlayers} different players contributed.
 * This class holds only the rules; storing contributions is the job of {@link CoopService}.
 */
public class CoopPuzzle implements Puzzle {

    public static final int DEFAULT_MIN_PLAYERS = 2;

    private final String id;
    private final TextAnswerPuzzle answer;
    private final int minPlayers;
    private final List<String> pieceIds;

    public CoopPuzzle(String id, String correctAnswer, Integer minPlayers, List<String> pieceIds) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Ο γρίφος συνεργασίας χρειάζεται id.");
        }
        int required = minPlayers == null ? DEFAULT_MIN_PLAYERS : minPlayers;
        if (required < 2) {
            throw new IllegalArgumentException("Ο γρίφος συνεργασίας χρειάζεται τουλάχιστον 2 παίκτες: " + id);
        }
        if (pieceIds == null || pieceIds.size() < required) {
            // Each player gives one piece, so fewer pieces than players would make the puzzle unsolvable.
            throw new IllegalArgumentException(
                    "Ο γρίφος συνεργασίας χρειάζεται τουλάχιστον " + required + " κομμάτια: " + id);
        }
        if (pieceIds.stream().anyMatch(piece -> piece == null || piece.isBlank())) {
            throw new IllegalArgumentException("Κενό κομμάτι στον γρίφο συνεργασίας: " + id);
        }
        if (Set.copyOf(pieceIds).size() != pieceIds.size()) {
            throw new IllegalArgumentException("Διπλό κομμάτι στον γρίφο συνεργασίας: " + id);
        }
        this.id = id;
        this.answer = new TextAnswerPuzzle(id, correctAnswer);
        this.minPlayers = required;
        this.pieceIds = List.copyOf(pieceIds);
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public boolean isCorrect(String answer) {
        return this.answer.isCorrect(answer);
    }

    public int minPlayers() {
        return minPlayers;
    }

    public List<String> pieceIds() {
        return pieceIds;
    }

    public boolean hasPiece(String pieceId) {
        return pieceId != null && pieceIds.contains(pieceId);
    }

    /**
     * True when all pieces have been contributed by at least {@code minPlayers} different players.
     */
    public boolean isReady(Collection<CoopContribution> contributions) {
        if (contributions == null) {
            return false;
        }
        Set<String> givenPieces = contributions.stream()
                .map(CoopContribution::getPieceId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        long distinctPlayers = contributions.stream()
                .map(CoopContribution::getUsername)
                .filter(Objects::nonNull)
                .distinct()
                .count();
        return givenPieces.containsAll(pieceIds) && distinctPlayers >= minPlayers;
    }
}
