package com.ihu.escapehub.puzzle;

import com.ihu.escapehub.team.Team;
import com.ihu.escapehub.team.TeamRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

/**
 * Stores and reads contributions to cooperative puzzles.
 * The rule "is the puzzle ready?" lives in {@link CoopPuzzle}; this class only loads the data for it.
 */
@Service
public class CoopService {

    private final CoopContributionRepository contributionRepository;
    private final TeamRepository teamRepository;

    public CoopService(CoopContributionRepository contributionRepository, TeamRepository teamRepository) {
        this.contributionRepository = contributionRepository;
        this.teamRepository = teamRepository;
    }

    // No @Transactional: a DataIntegrityViolationException would mark the transaction rollback-only
    // (same reason as in PuzzleService.submit).
    public ContributionResult contribute(Long teamId, String username, CoopPuzzle puzzle, String pieceId) {
        if (teamId == null || username == null || username.isBlank() || puzzle == null) {
            throw new IllegalArgumentException("Η ομάδα, ο χρήστης και ο γρίφος είναι υποχρεωτικά.");
        }
        ensureMember(teamId, username);

        if (!puzzle.hasPiece(pieceId)) {
            return ContributionResult.UNKNOWN_PIECE;
        }
        if (contributionRepository.existsByTeamIdAndPuzzleIdAndUsername(teamId, puzzle.id(), username)) {
            return ContributionResult.ALREADY_CONTRIBUTED;
        }
        if (contributionRepository.existsByTeamIdAndPuzzleIdAndPieceId(teamId, puzzle.id(), pieceId)) {
            return ContributionResult.PIECE_TAKEN;
        }

        try {
            contributionRepository.saveAndFlush(
                    new CoopContribution(teamId, puzzle.id(), pieceId, username, LocalDateTime.now()));
            return ContributionResult.ACCEPTED;
        } catch (DataIntegrityViolationException e) {
            // Another request got in between the checks and the save; the database kept the first one.
            if (contributionRepository.existsByTeamIdAndPuzzleIdAndUsername(teamId, puzzle.id(), username)) {
                return ContributionResult.ALREADY_CONTRIBUTED;
            }
            if (contributionRepository.existsByTeamIdAndPuzzleIdAndPieceId(teamId, puzzle.id(), pieceId)) {
                return ContributionResult.PIECE_TAKEN;
            }
            throw e;
        }
    }

    public boolean isReady(Long teamId, CoopPuzzle puzzle) {
        if (teamId == null || puzzle == null) {
            return false;
        }
        return puzzle.isReady(load(teamId, puzzle.id()));
    }

    /** Usernames of the players who have contributed so far, in the order they did it. */
    public List<String> contributors(Long teamId, String puzzleId) {
        if (teamId == null || puzzleId == null) {
            return List.of();
        }
        return load(teamId, puzzleId).stream()
                .map(CoopContribution::getUsername)
                .toList();
    }

    private List<CoopContribution> load(Long teamId, String puzzleId) {
        return contributionRepository.findByTeamIdAndPuzzleIdOrderByContributedAtAsc(teamId, puzzleId);
    }

    private void ensureMember(Long teamId, String username) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException("Η ομάδα δεν βρέθηκε: " + teamId));
        boolean isMember = team.getMembers().stream()
                .anyMatch(member -> username.equals(member.getUsername()));
        if (!isMember) {
            throw new AccessDeniedException("Δεν είσαι μέλος αυτής της ομάδας.");
        }
    }
}
