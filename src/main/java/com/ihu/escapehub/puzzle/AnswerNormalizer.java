package com.ihu.escapehub.puzzle;

import java.text.Normalizer;
import java.util.Locale;

public final class AnswerNormalizer {
    private AnswerNormalizer() {
    }

    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String noAccents = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return noAccents.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .strip();
    }
}