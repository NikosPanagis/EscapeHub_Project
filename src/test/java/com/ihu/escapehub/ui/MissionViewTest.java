package com.ihu.escapehub.ui;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MissionViewTest {

    @Test
    void durationOverAnHourShowsHoursAndMinutes() {
        assertEquals("1 ώ 12 λ", MissionView.formatDuration(Duration.ofMinutes(72)));
    }

    @Test
    void durationUnderAnHourShowsOnlyMinutes() {
        assertEquals("5 λ", MissionView.formatDuration(Duration.ofMinutes(5)));
    }
    @Test
    void durationUnderAMinuteIsNotShownAsZero() {
        assertEquals("λιγότερο από 1 λ", MissionView.formatDuration(Duration.ofSeconds(40)));
    }
}