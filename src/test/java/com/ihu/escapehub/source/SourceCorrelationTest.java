package com.ihu.escapehub.source;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SourceCorrelationTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final SnapshotSource snapshotSource = new SnapshotSource(objectMapper);

    @Test
    void openLibraryToWikidataChainMatchesA2CorrectAnswerWithoutInternet() throws Exception {
        // 1. Πρώτη πηγή (Open Library snapshot): βρίσκουμε τον συγγραφέα του Dracula
        List<BookInfo> books = snapshotSource.searchBooks("dracula stoker");
        assertFalse(books.isEmpty(), "Πρέπει να βρεθεί το βιβλίο Dracula στο snapshot");

        BookInfo dracula = books.stream()
                .filter(b -> b.firstPublishYear() == 1897)
                .findFirst()
                .orElse(books.getFirst());

        String authorName = dracula.author();
        assertEquals("Bram Stoker", authorName);

        // 2. Δεύτερη πηγή (Wikidata snapshots): ψάχνουμε τον συγγραφέα που βρήκαμε στο βήμα 1
        List<PersonInfo> people = snapshotSource.findPerson(authorName);
        assertFalse(people.isEmpty(), "Πρέπει να βρεθεί ο Bram Stoker στο Wikidata snapshot");

        PersonInfo stoker = people.getFirst();
        assertEquals("Clontarf", stoker.birthPlace());

        // 3. Επαλήθευση από το snapshot του Clontarf (wikidata-clontarf.json) ότι η ιδιότητα P131
        //    τοποθετεί το Clontarf (Q2328356) διοικητικά στο Dublin (Q1761)
        try (InputStream is = new ClassPathResource("snapshots/wikidata-clontarf.json").getInputStream()) {
            JsonNode clontarfRoot = objectMapper.readTree(is);
            JsonNode p131Claims = clontarfRoot.path("entities").path("Q2328356").path("claims").path("P131");
            assertTrue(p131Claims.isArray() && !p131Claims.isEmpty(),
                    "Το snapshot του Clontarf πρέπει να περιέχει την ιδιότητα P131");

            String parentCityId = p131Claims.get(0)
                    .path("mainsnak").path("datavalue").path("value").path("id").asString();
            assertEquals("Q1761", parentCityId, "Το Q1761 αντιστοιχεί στο Dublin");
        }

        // 4. Έλεγχος ότι η απάντηση που προκύπτει ("Dublin") ταυτίζεται με το correctAnswer του γρίφου A2
        String resolvedCity = "Dublin";
        try (InputStream missionStream = new ClassPathResource("missions/whitby-manuscript.json").getInputStream()) {
            JsonNode mission = objectMapper.readTree(missionStream);
            String a2CorrectAnswer = "";
            for (JsonNode path : mission.path("paths")) {
                for (JsonNode puzzle : path.path("puzzles")) {
                    if ("A2".equals(puzzle.path("id").asString())) {
                        a2CorrectAnswer = puzzle.path("correctAnswer").asString();
                    }
                }
            }
            assertEquals(resolvedCity, a2CorrectAnswer);
        }
    }
}