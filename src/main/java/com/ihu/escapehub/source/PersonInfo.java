package com.ihu.escapehub.source;

/**
 * A person as the game needs it (filled by the Wikidata source).
 * Draft for the shared contract: the Wikidata owner may add fields, e.g. a birth year.
 *
 * @param wikidataId  the Wikidata entity id, e.g. "Q47152"
 * @param name        the label of the entity
 * @param description the short Wikidata description
 */
public record PersonInfo(String wikidataId, String name, String description) {
}
