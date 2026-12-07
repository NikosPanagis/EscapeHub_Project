package com.ihu.escapehub.source;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OpenLibraryPropertiesTest {

    private static final Duration THREE_SECONDS = Duration.ofSeconds(3);

    private static OpenLibraryProperties props(Duration connect, Duration read, Duration interval, int max) {
        return new OpenLibraryProperties("https://openlibrary.org", "UA", connect, read, interval, max);
    }

    @Test
    void validSettings_areAccepted() {
        assertDoesNotThrow(() -> props(THREE_SECONDS, THREE_SECONDS, Duration.ZERO, 1));
        assertDoesNotThrow(() -> props(THREE_SECONDS, THREE_SECONDS, Duration.ofSeconds(1), 100));
    }

    @Test
    void zeroOrMissingTimeout_isRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> props(Duration.ZERO, THREE_SECONDS, Duration.ZERO, 10));
        assertThrows(IllegalArgumentException.class,
                () -> props(THREE_SECONDS, null, Duration.ZERO, 10));
    }

    @Test
    void negativeInterval_isRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> props(THREE_SECONDS, THREE_SECONDS, Duration.ofMillis(-1), 10));
    }

    @Test
    void maxResultsOutOfRange_isRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> props(THREE_SECONDS, THREE_SECONDS, Duration.ZERO, 0));
        assertThrows(IllegalArgumentException.class,
                () -> props(THREE_SECONDS, THREE_SECONDS, Duration.ZERO, 101));
    }
}
