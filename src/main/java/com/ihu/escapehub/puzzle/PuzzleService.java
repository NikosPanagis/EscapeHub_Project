package com.ihu.escapehub.puzzle;

import com.ihu.escapehub.mission.MissionDefinition;
import com.ihu.escapehub.mission.MissionLoader;
import com.ihu.escapehub.mission.PathDefinition;
import com.ihu.escapehub.mission.PuzzleDefinition;
import com.ihu.escapehub.unlock.StageLockedException;
import com.ihu.escapehub.unlock.UnlockService;
import com.ihu.escapehub.progress.ProgressService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class PuzzleService {

    private final MissionLoader missionLoader;
    private final SolvedPuzzleRepository solvedPuzzleRepository;
    private final EvidenceUnlocker evidenceUnlocker;
    private final PuzzleFactory puzzleFactory;
    private final UnlockService unlockService;
    private final CoopService coopService;
    private final ProgressService progressService;

    public PuzzleService(MissionLoader missionLoader,
                         SolvedPuzzleRepository solvedPuzzleRepository,
                         EvidenceUnlocker evidenceUnlocker,
                         PuzzleFactory puzzleFactory) {
        this(missionLoader, solvedPuzzleRepository, evidenceUnlocker, puzzleFactory, null,null, null);
    }

    @Autowired
    public PuzzleService(MissionLoader missionLoader,
                         SolvedPuzzleRepository solvedPuzzleRepository,
                         EvidenceUnlocker evidenceUnlocker,
                         PuzzleFactory puzzleFactory,
                         UnlockService unlockService,
                         CoopService coopService,
                         ProgressService progressService) {
        this.missionLoader = missionLoader;
        this.solvedPuzzleRepository = solvedPuzzleRepository;
        this.evidenceUnlocker = evidenceUnlocker;
        this.puzzleFactory = puzzleFactory;
        this.unlockService = unlockService;
        this.coopService = coopService;
        this.progressService = progressService;
    }

    public PuzzleStatus status(Long teamId, String puzzleId) {
        if (solvedPuzzleRepository.existsByTeamIdAndPuzzleId(teamId, puzzleId)) {
            return PuzzleStatus.SOLVED;
        }
        return PuzzleStatus.UNSOLVED;
    }

    public PuzzleStatus submit(Long teamId, String puzzleId, String answer) {
        return submit(teamId, null, puzzleId, answer);
    }

    // Σημείωση: Δεν χρησιμοποιείται @Transactional εδώ, γιατί σε περίπτωση DataIntegrityViolationException
    // το transaction θα μαρκαριζόταν ως rollback-only και θα πετούσε UnexpectedRollbackException.
    /**
     * Same as {@link #submit(Long, String, String)}, but also records in the evidence journal
     * which player solved the puzzle ({@code username} may be {@code null} when unknown).
     */
    public PuzzleStatus submit(Long teamId, String username, String puzzleId, String answer) {
        ensureStageUnlocked(teamId, puzzleId);

        PuzzleDefinition definition = findPuzzleDefinition(puzzleId)
                .orElseThrow(() -> new IllegalArgumentException("Ο γρίφος δεν βρέθηκε: " + puzzleId));

        ensurePuzzleUnlocked(teamId, definition);

        Puzzle puzzle = puzzleFactory.create(definition);

        // Checked before the answer, so a player cannot learn whether the answer is right
        // before the team has finished its part of the cooperation.
        if (puzzle instanceof CoopPuzzle coopPuzzle && !isCoopReady(teamId, coopPuzzle)) {
            return PuzzleStatus.WAITING_FOR_TEAM;
        }

        if (!puzzle.isCorrect(answer)) {
            return status(teamId, puzzleId);
        }

        if (!solvedPuzzleRepository.existsByTeamIdAndPuzzleId(teamId, puzzleId)) {
            try {
                solvedPuzzleRepository.save(new SolvedPuzzle(teamId, puzzleId, LocalDateTime.now()));
            } catch (DataIntegrityViolationException e) {
                if (solvedPuzzleRepository.existsByTeamIdAndPuzzleId(teamId, puzzleId)) {
                    return PuzzleStatus.SOLVED; // άλλος παίκτης το έλυσε ταυτόχρονα
                }
                throw e;
            }
            evidenceUnlocker.unlock(teamId, definition.evidenceKey(), username);
            finishMissionIfComplete(teamId, puzzleId);
        }

        return PuzzleStatus.SOLVED;
    }

    /** Βρίσκει την αποστολή του γρίφου και ζητά να κλείσει, αν τελείωσε. */
    private void finishMissionIfComplete(Long teamId, String puzzleId) {
        if (progressService == null) {
            return;
        }
        missionIdOf(puzzleId).ifPresent(missionId -> progressService.finishIfComplete(teamId, missionId));
    }

    /** Σε ποια αποστολή ανήκει ο γρίφος. Κενό αν ο γρίφος δεν υπάρχει. */
    public Optional<String> missionIdOf(String puzzleId) {
        for (MissionDefinition mission : missionLoader.findAll()) {
            if (mission.paths() == null) continue;
            boolean containsPuzzle = mission.paths().stream()
                    .filter(path -> path.puzzles() != null)
                    .flatMap(path -> path.puzzles().stream())
                    .anyMatch(puzzle -> puzzle.id().equals(puzzleId));
            if (containsPuzzle) {
                return Optional.of(mission.id());
            }
        }
        return Optional.empty();
    }

    private void ensurePuzzleUnlocked(Long teamId, PuzzleDefinition definition) {
        if (unlockService == null || definition.requires() == null || definition.requires().isEmpty()) {
            return;
        }
        if (!unlockService.hasRequiredEvidence(teamId, definition.requires())) {
            throw new StageLockedException("Λείπουν απαιτούμενα στοιχεία για τον γρίφο: " + definition.id());
        }
    }

    /**
     * A player gives their piece of a cooperative puzzle.
     * The same stage rule as {@link #submit(Long, String, String, String)} applies,
     * so a locked path cannot be played through this call.
     *
     * @throws StageLockedException     if the puzzle's path is still locked for the team
     * @throws IllegalArgumentException if the puzzle does not exist or is not cooperative
     */
    public ContributionResult contribute(Long teamId, String username, String puzzleId, String pieceId) {
        ensureStageUnlocked(teamId, puzzleId);
        return coopService().contribute(teamId, username, coopPuzzle(puzzleId), pieceId);
    }

    /** Usernames of the players who have given a piece so far, for the cooperative puzzle screen. */
    public List<String> contributors(Long teamId, String puzzleId) {
        return coopService().contributors(teamId, puzzleId);
    }

    private CoopPuzzle coopPuzzle(String puzzleId) {
        PuzzleDefinition definition = findPuzzleDefinition(puzzleId)
                .orElseThrow(() -> new IllegalArgumentException("Ο γρίφος δεν βρέθηκε: " + puzzleId));
        if (puzzleFactory.create(definition) instanceof CoopPuzzle coop) {
            return coop;
        }
        throw new IllegalArgumentException("Ο γρίφος δεν είναι γρίφος συνεργασίας: " + puzzleId);
    }

    private CoopService coopService() {
        if (coopService == null) {
            throw new IllegalStateException("Οι γρίφοι συνεργασίας δεν είναι διαθέσιμοι.");
        }
        return coopService;
    }

    private boolean isCoopReady(Long teamId, CoopPuzzle puzzle) {
        // Without CoopService we cannot know who contributed, so the puzzle stays closed.
        return coopService != null && coopService.isReady(teamId, puzzle);
    }

    private void ensureStageUnlocked(Long teamId, String puzzleId) {
        if (unlockService == null) {
            return;
        }
        for (MissionDefinition mission : missionLoader.findAll()) {
            if (mission.paths() == null) continue;
            for (PathDefinition path : mission.paths()) {
                if (path.puzzles() == null) continue;
                boolean containsPuzzle = path.puzzles().stream()
                        .anyMatch(p -> p.id().equals(puzzleId));
                if (containsPuzzle && !unlockService.isUnlocked(teamId, mission.id(), path.id())) {
                    throw new StageLockedException("Το στάδιο είναι κλειδωμένο για τον γρίφο: " + puzzleId);
                }
            }
        }
    }

    public Optional<PuzzleDefinition> findPuzzleDefinition(String puzzleId) {
        for (MissionDefinition mission : missionLoader.findAll()) {
            if (mission.paths() == null) continue;
            for (PathDefinition path : mission.paths()) {
                if (path.puzzles() == null) continue;
                for (PuzzleDefinition puzzle : path.puzzles()) {
                    if (puzzle.id().equals(puzzleId)) {
                        return Optional.of(puzzle);
                    }
                }
            }
        }
        return Optional.empty();
    }

    public Optional<PuzzleDefinition> getFirstAvailablePuzzle() {
        for (MissionDefinition mission : missionLoader.findAll()) {
            if (mission.paths() == null) continue;
            for (PathDefinition path : mission.paths()) {
                if (path.puzzles() != null && !path.puzzles().isEmpty()) {
                    return Optional.of(path.puzzles().getFirst());
                }
            }
        }
        return Optional.empty();
    }
}