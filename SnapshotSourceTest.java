package com.ihu.escapehub.source;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SnapshotSourceTest {

    private final SnapshotSource source = new SnapshotSource(new ObjectMapper());

    @Test
    void readsDraculaFromSnapshot() {
        List<BookInfo> books = source.searchBooks("dracula stoker");

        assertFalse(books.isEmpty());
        assertEquals("Dracula", books.get(0).title());
        assertEquals(1897, books.get(0).firstPublishYear());
    }

    @Test
    void readsFrankensteinFromSnapshot() {
        List<BookInfo> books = source.searchBooks("frankenstein shelley");

        assertFalse(books.isEmpty());
        assertEquals("Frankenstein; or, The Modern Prometheus", books.get(0).title());
        assertEquals("Mary Shelley", books.get(0).author());
        assertEquals(1818, books.get(0).firstPublishYear());
    }

    @Test
    void unknownQueryFailsWithClearMessage() {
        assertThrows(IllegalStateException.class, () -> source.searchBooks("unknown thing"));
    }

    @Test
    void readsBramStokerFromSnapshot() {
        List<PersonInfo> people = source.findPerson("Bram Stoker");

        assertFalse(people.isEmpty());
        PersonInfo stoker = people.get(0);
        assertEquals("Q36184", stoker.wikidataId());
        assertEquals("Bram Stoker", stoker.name());
        assertEquals(1847, stoker.birthYear());
        assertEquals("Clontarf", stoker.birthPlace());
    }

    @Test
    void unknownPersonFailsWithClearMessage() {
        assertThrows(IllegalStateException.class, () -> source.findPerson("unknown person"));
    }
}