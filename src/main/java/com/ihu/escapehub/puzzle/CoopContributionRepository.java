package com.ihu.escapehub.puzzle;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CoopContributionRepository extends JpaRepository<CoopContribution, Long> {

    List<CoopContribution> findByTeamIdAndPuzzleIdOrderByContributedAtAsc(Long teamId, String puzzleId);

    boolean existsByTeamIdAndPuzzleIdAndUsername(Long teamId, String puzzleId, String username);

    boolean existsByTeamIdAndPuzzleIdAndPieceId(Long teamId, String puzzleId, String pieceId);
}
