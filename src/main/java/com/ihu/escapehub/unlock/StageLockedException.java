package com.ihu.escapehub.unlock;

public class StageLockedException extends RuntimeException {
    public StageLockedException(String message) {
        super(message);
    }
}