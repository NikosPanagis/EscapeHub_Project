package com.ihu.escapehub.ui;

import com.ihu.escapehub.mission.MissionLoader;
import com.ihu.escapehub.mission.PathDefinition;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class LockedPathTextTest {

    @Test
    void lockedVaultShowsNamesInsteadOfKeys() throws IOException {
        MissionLoader loader = new MissionLoader(new ObjectMapper());
        PathDefinition vault = loader.findById("whitby-manuscript").orElseThrow().paths().stream()
                .filter(path -> "path-final".equals(path.id()))
                .findFirst()
                .orElseThrow();

        String text = MissionView.lockedText(vault, loader);

        assertEquals("Κλειδωμένη. Χρειάζονται 4 στοιχεία: η χρονιά, η πόλη, "
                + "η λέξη του ημερολογίου, η λέξη του τηλεγραφήματος", text);
        for (String key : vault.safeRequires()) {
            assertFalse(text.contains(key));
        }
        for (String part : List.of("1897", "DUBLIN", "RAVEN", "NIGHT")) {
            assertFalse(text.toUpperCase(Locale.ROOT).contains(part));
        }
    }
}
