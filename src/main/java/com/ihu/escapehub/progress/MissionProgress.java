package com.ihu.escapehub.progress;

import java.time.Instant;
import java.util.List;

/**
 * Η πρόοδος μιας ομάδας σε μια αποστολή.
 * Δεν περιέχει ποτέ σωστές απαντήσεις γρίφων.
 */
public record MissionProgress(
        String missionId,
        Instant startedAt,
        Instant finishedAt,
        List<String> solvedPuzzleIds,
        int solvedCount,
        int totalPuzzles
) {
}