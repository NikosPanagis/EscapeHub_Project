package com.ihu.escapehub.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vaadin.flow.component.button.Button;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SequencePuzzlePanelTest {

    private final List<String> answers = new ArrayList<>();

    private SequencePuzzlePanel panel(boolean accept) {
        return new SequencePuzzlePanel(List.of("πρώτο", "δεύτερο", "τρίτο"), answer -> {
            answers.add(answer);
            return accept;
        });
    }

    @Test
    void showsOneButtonPerStep() {
        SequencePuzzlePanel panel = panel(true);

        assertEquals(3, panel.stepButtons.size());
        assertEquals("1) πρώτο", panel.stepButtons.getFirst().getText());
        assertTrue(panel.stepButtons.stream().allMatch(Button::isEnabled));
    }

    @Test
    void sendsOrderAndLocksWhenCorrect() {
        SequencePuzzlePanel panel = panel(true);

        panel.stepButtons.get(2).click();
        panel.stepButtons.get(0).click();
        assertEquals("Η σειρά σου: 3 → 1", panel.chosenText.getText());
        panel.stepButtons.get(1).click();

        assertEquals(List.of("3,1,2"), answers);
        assertTrue(panel.stepButtons.stream().noneMatch(Button::isEnabled));
        assertFalse(panel.resetButton.isEnabled());
    }

    @Test
    void startsAgainWhenWrong() {
        SequencePuzzlePanel panel = panel(false);

        panel.stepButtons.get(0).click();
        panel.stepButtons.get(1).click();
        panel.stepButtons.get(2).click();

        assertEquals(List.of("1,2,3"), answers);
        assertTrue(panel.stepButtons.stream().allMatch(Button::isEnabled));
        assertEquals("Η σειρά σου: διάλεξε το πρώτο βήμα.", panel.chosenText.getText());
    }

    @Test
    void resetButtonClearsChoices() {
        SequencePuzzlePanel panel = panel(true);

        panel.stepButtons.get(1).click();
        panel.resetButton.click();

        assertTrue(answers.isEmpty());
        assertTrue(panel.stepButtons.stream().allMatch(Button::isEnabled));
    }
}
