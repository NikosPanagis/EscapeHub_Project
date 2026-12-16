package com.ihu.escapehub.puzzle;

public interface EvidenceUnlocker {

    /**
     * Adds the evidence to the team's shared journal.
     *
     * @param foundBy username of the player who found it, or {@code null} when unknown
     */
    void unlock(Long teamId, String evidenceKey, String foundBy);
}