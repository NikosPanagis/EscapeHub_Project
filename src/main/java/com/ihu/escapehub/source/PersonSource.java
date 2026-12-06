package com.ihu.escapehub.source;

import java.util.List;

/**
 * Anything that can look up people: the live Wikidata client or the stored snapshots.
 */
public interface PersonSource {

    /**
     * Looks up people by name.
     *
     * @param name a person's name, e.g. "Bram Stoker"; a blank name returns an empty list
     * @return matching people, never {@code null}
     * @throws SourceUnavailableException if the source cannot answer (timeout, network, HTTP error)
     */
    List<PersonInfo> findPerson(String name);
}
