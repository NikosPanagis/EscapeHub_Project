package com.ihu.escapehub.source;

public class SourceUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String sourceName;

    public SourceUnavailableException(String sourceName, Throwable cause) {
        super("Η πηγή " + sourceName + " δεν είναι διαθέσιμη αυτή τη στιγμή. Δοκίμασε ξανά σε λίγο.", cause);
        this.sourceName = sourceName;
    }

    public String getSourceName() {
        return sourceName;
    }
}
