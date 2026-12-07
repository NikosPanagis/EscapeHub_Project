package com.ihu.escapehub.source;

import java.util.ArrayList;
import java.util.List;

public final class OpenLibraryMapper {

    private OpenLibraryMapper() {
    }

    public static List<BookInfo> toBooks(OpenLibrarySearchResponse response) {
        if (response == null || response.docs() == null) {
            return List.of();
        }
        List<BookInfo> books = new ArrayList<>();
        for (OpenLibrarySearchResponse.Doc doc : response.docs()) {
            if (isUsable(doc)) {
                books.add(new BookInfo(doc.title().trim(), firstAuthor(doc), doc.firstPublishYear()));
            }
        }
        return List.copyOf(books);
    }

    private static boolean isUsable(OpenLibrarySearchResponse.Doc doc) {
        return doc != null
                && doc.title() != null
                && !doc.title().isBlank()
                && doc.firstPublishYear() != null;
    }

    private static String firstAuthor(OpenLibrarySearchResponse.Doc doc) {
        List<String> authors = doc.authorNames();
        if (authors == null || authors.isEmpty() || authors.get(0) == null || authors.get(0).isBlank()) {
            return BookInfo.UNKNOWN_AUTHOR;
        }
        return authors.get(0).trim();
    }
}
