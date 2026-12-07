package com.ihu.escapehub.source;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenLibraryMapperTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    private OpenLibrarySearchResponse readFixture() throws IOException {
        try (InputStream is = getClass().getResourceAsStream("/openlibrary/search-dracula.json")) {
            return objectMapper.readValue(is, OpenLibrarySearchResponse.class);
        }
    }

    @Test
    void toBooks_keepsTitleFirstAuthorAndYear() throws IOException {
        List<BookInfo> books = OpenLibraryMapper.toBooks(readFixture());

        assertEquals(new BookInfo("Dracula", "Bram Stoker", 1897), books.get(0));
        assertEquals(new BookInfo("Dracula's Guest", "Bram Stoker", 1914), books.get(1));
    }

    @Test
    void toBooks_skipsResultsWithoutYear() throws IOException {
        List<BookInfo> books = OpenLibraryMapper.toBooks(readFixture());

        assertEquals(3, books.size());
        assertTrue(books.stream().noneMatch(b -> b.title().equals("Dracula (study guide)")));
    }

    @Test
    void toBooks_missingAuthor_usesUnknownAuthor() throws IOException {
        List<BookInfo> books = OpenLibraryMapper.toBooks(readFixture());

        assertEquals(new BookInfo("The Annotated Dracula", BookInfo.UNKNOWN_AUTHOR, 1975), books.get(2));
    }

    @Test
    void toBooks_skipsBlankTitleAndNullDoc() {
        OpenLibrarySearchResponse response = new OpenLibrarySearchResponse(Arrays.asList(
                new OpenLibrarySearchResponse.Doc("  ", List.of("Someone"), 1900),
                null,
                new OpenLibrarySearchResponse.Doc(" Dracula ", List.of(" Bram Stoker "), 1897)));

        assertEquals(List.of(new BookInfo("Dracula", "Bram Stoker", 1897)), OpenLibraryMapper.toBooks(response));
    }

    @Test
    void toBooks_blankFirstAuthor_usesUnknownAuthor() {
        OpenLibrarySearchResponse response = new OpenLibrarySearchResponse(List.of(
                new OpenLibrarySearchResponse.Doc("Dracula", List.of(" "), 1897)));

        assertEquals(BookInfo.UNKNOWN_AUTHOR, OpenLibraryMapper.toBooks(response).get(0).author());
    }

    @Test
    void toBooks_nullResponseOrNullDocs_returnsEmptyList() {
        assertTrue(OpenLibraryMapper.toBooks(null).isEmpty());
        assertTrue(OpenLibraryMapper.toBooks(new OpenLibrarySearchResponse(null)).isEmpty());
    }
}
