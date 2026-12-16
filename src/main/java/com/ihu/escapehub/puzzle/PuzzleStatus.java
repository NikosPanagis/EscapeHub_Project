package com.ihu.escapehub.puzzle;

public enum PuzzleStatus {
    UNSOLVED,
    SOLVED,
    /** Cooperative puzzle: the team has not yet given all pieces from enough different players. */
    WAITING_FOR_TEAM
}