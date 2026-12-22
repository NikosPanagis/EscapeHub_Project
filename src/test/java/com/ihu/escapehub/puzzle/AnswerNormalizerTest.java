package com.ihu.escapehub.puzzle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnswerNormalizerTest {

    @Test
    void normalizesCasePunctuationAndSpacing() {
        String expected = "1897 stoker";
        assertEquals(expected, AnswerNormalizer.normalize("1897 & Stoker"));
        assertEquals(expected, AnswerNormalizer.normalize("1897, stoker"));
        assertEquals(expected, AnswerNormalizer.normalize("  1897   Stoker  "));
    }

    @Test
    void removesGreekAccents() {
        assertEquals("δουβλινο", AnswerNormalizer.normalize("Δουβλίνο"));
        assertEquals("δουβλινο", AnswerNormalizer.normalize("δουβλινο"));
    }

    @Test
    void handlesNullAndBlank() {
        assertEquals("", AnswerNormalizer.normalize(null));
        assertEquals("", AnswerNormalizer.normalize("   "));
    }
}