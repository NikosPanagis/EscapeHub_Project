package com.ihu.escapehub.source;

/**
 * A book as the game needs it: only the three fields a puzzle or the search screen uses.
 * It does not depend on any external API, so Open Library and snapshots produce the same type.
 *
 * @param title            the book title
 * @param author           the first listed author, or {@link #UNKNOWN_AUTHOR} if the source has none
 * @param firstPublishYear the year of the first edition
 */
public record BookInfo(String title, String author, int firstPublishYear) {

    /** Shown when the source lists no author, so the screens never have to handle null. */
    public static final String UNKNOWN_AUTHOR = "Unknown author";
}
