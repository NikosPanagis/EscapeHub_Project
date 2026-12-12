package com.ihu.escapehub.puzzle;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

/**
 * One piece contributed by one player to a cooperative puzzle.
 * Every contribution is a new row, so concurrent contributions never overwrite each other.
 * The database enforces the rules: one piece per player, and each piece only once per team.
 */
@Entity
@Table(
        name = "coop_contributions",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_coop_team_puzzle_user",
                        columnNames = {"team_id", "puzzle_id", "username"}),
                @UniqueConstraint(name = "uk_coop_team_puzzle_piece",
                        columnNames = {"team_id", "puzzle_id", "piece_id"})
        }
)
public class CoopContribution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "team_id", nullable = false)
    private Long teamId;

    @Column(name = "puzzle_id", nullable = false)
    private String puzzleId;

    @Column(name = "piece_id", nullable = false)
    private String pieceId;

    @Column(name = "username", nullable = false)
    private String username;

    @Column(name = "contributed_at", nullable = false)
    private LocalDateTime contributedAt;

    protected CoopContribution() {
    }

    public CoopContribution(Long teamId, String puzzleId, String pieceId,
                            String username, LocalDateTime contributedAt) {
        this.teamId = teamId;
        this.puzzleId = puzzleId;
        this.pieceId = pieceId;
        this.username = username;
        this.contributedAt = contributedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getTeamId() {
        return teamId;
    }

    public String getPuzzleId() {
        return puzzleId;
    }

    public String getPieceId() {
        return pieceId;
    }

    public String getUsername() {
        return username;
    }

    public LocalDateTime getContributedAt() {
        return contributedAt;
    }
}
