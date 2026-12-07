package com.ihu.escapehub.source;

/**
 * A source that answers both kinds of question, e.g. the snapshot source that serves
 * stored Open Library and Wikidata responses.
 *
 * <p>The live clients implement only the half they support ({@link BookSource} for Open Library,
 * {@link PersonSource} for Wikidata), so no class has to throw "not supported".
 * Not to be confused with {@code javax.sql.DataSource} (the database connection).
 */
public interface DataSource extends BookSource, PersonSource {
}
