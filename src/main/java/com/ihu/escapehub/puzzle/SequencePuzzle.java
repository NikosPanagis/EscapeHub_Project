package com.ihu.escapehub.puzzle;

import java.util.ArrayList;
import java.util.List;

public class SequencePuzzle implements Puzzle {

    private final String id;
    private final List<String> steps;
    private final List<Integer> correctOrder;

    public SequencePuzzle(String id, List<String> steps, String correctOrder) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Ο γρίφος σειράς χρειάζεται id.");
        }
        if (steps == null || steps.isEmpty()) {
            throw new IllegalArgumentException("Ο γρίφος σειράς χρειάζεται βήματα: " + id);
        }
        if (steps.stream().anyMatch(step -> step == null || step.isBlank())) {
            throw new IllegalArgumentException("Κενό βήμα στον γρίφο σειράς: " + id);
        }
        List<Integer> order = parseOrder(correctOrder);
        if (!isPermutation(order, steps.size())) {
            throw new IllegalArgumentException(
                    "Η σωστή σειρά πρέπει να έχει μία φορά κάθε βήμα από 1 έως " + steps.size() + ": " + id);
        }
        this.id = id;
        this.steps = List.copyOf(steps);
        this.correctOrder = order;
    }

    @Override
    public String id() {
        return id;
    }

    public List<String> steps() {
        return steps;
    }

    @Override
    public boolean isCorrect(String answer) {
        return correctOrder.equals(parseOrder(answer));
    }

    static List<Integer> parseOrder(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        List<Integer> order = new ArrayList<>();
        try {
            for (String part : text.strip().split("[,\\s]+")) {
                order.add(Integer.parseInt(part));
            }
        } catch (NumberFormatException e) {
            return List.of();
        }
        return List.copyOf(order);
    }

    private static boolean isPermutation(List<Integer> order, int size) {
        if (order.size() != size) {
            return false;
        }
        boolean[] seen = new boolean[size + 1];
        for (int number : order) {
            if (number < 1 || number > size || seen[number]) {
                return false;
            }
            seen[number] = true;
        }
        return true;
    }
}
