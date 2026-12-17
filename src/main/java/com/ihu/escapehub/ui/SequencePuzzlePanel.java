package com.ihu.escapehub.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class SequencePuzzlePanel extends VerticalLayout {

    final List<Button> stepButtons = new ArrayList<>();
    final Paragraph chosenText = new Paragraph();
    final Button resetButton = new Button("Ξεκίνα από την αρχή");

    private final List<Integer> chosen = new ArrayList<>();
    private final int stepCount;
    private final Predicate<String> onComplete;

    public SequencePuzzlePanel(List<String> steps, Predicate<String> onComplete) {
        this.stepCount = steps.size();
        this.onComplete = onComplete;
        setPadding(false);
        for (int i = 0; i < stepCount; i++) {
            int number = i + 1;
            Button button = new Button(number + ") " + steps.get(i));
            button.setWidthFull();
            button.addClickListener(e -> choose(number));
            stepButtons.add(button);
            add(button);
        }
        resetButton.addClickListener(e -> reset());
        add(chosenText, resetButton);
        showChosen();
    }

    private void choose(int number) {
        if (chosen.contains(number)) {
            return;
        }
        chosen.add(number);
        stepButtons.get(number - 1).setEnabled(false);
        showChosen();
        if (chosen.size() < stepCount) {
            return;
        }
        String answer = chosen.stream().map(String::valueOf).collect(Collectors.joining(","));
        if (onComplete.test(answer)) {
            stepButtons.forEach(button -> button.setEnabled(false));
            resetButton.setEnabled(false);
        } else {
            reset();
        }
    }

    private void reset() {
        chosen.clear();
        stepButtons.forEach(button -> button.setEnabled(true));
        showChosen();
    }

    private void showChosen() {
        if (chosen.isEmpty()) {
            chosenText.setText("Η σειρά σου: διάλεξε το πρώτο βήμα.");
        } else {
            chosenText.setText("Η σειρά σου: "
                    + chosen.stream().map(String::valueOf).collect(Collectors.joining(" → ")));
        }
    }
}
