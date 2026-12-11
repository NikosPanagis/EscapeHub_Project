package com.ihu.escapehub.puzzle;

/**
 * Outcome of a contribution to a cooperative puzzle, so the screen can show the right message.
 */
public enum ContributionResult {
    /** The piece was stored for this player. */
    ACCEPTED,
    /** This player has already given a piece; another team member must give the next one. */
    ALREADY_CONTRIBUTED,
    /** Another player has already given this piece. */
    PIECE_TAKEN,
    /** The piece does not belong to this puzzle. */
    UNKNOWN_PIECE
}
