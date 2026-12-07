package com.ihu.escapehub.source;

import java.util.List;

/**
 * Anything that can search for books: the live Open Library client or the stored snapshots.
 * Callers depend on this interface, so tests and snapshot mode never reach the internet.
 */
public interface BookSource {

    /**
     * Searches for books matching free text.
     *
     * @param query free text, e.g. "Dracula Stoker"; a blank query returns an empty list
     * @return matching books, never {@code null}
     * @throws SourceUnavailableException if the source cannot answer (timeout, network, HTTP error)
     */
    List<BookInfo> searchBooks(String query);
}
