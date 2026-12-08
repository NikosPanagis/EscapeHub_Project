package com.ihu.escapehub.progress;

public class NotTeamMemberException extends RuntimeException {

    public NotTeamMemberException(Long teamId) {
        super("Δεν είσαι μέλος της ομάδας " + teamId);
    }
}