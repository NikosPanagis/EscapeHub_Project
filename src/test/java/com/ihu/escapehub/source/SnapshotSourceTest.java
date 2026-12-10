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
    void unknownQueryFailsWithClearMessage() {
        assertThrows(IllegalStateException.class, () -> source.searchBooks("unknown thing"));
    }
}