package com.ihu.escapehub.puzzle;

import com.ihu.escapehub.mission.MissionDefinition;
import com.ihu.escapehub.mission.MissionLoader;
import com.ihu.escapehub.mission.PathDefinition;
import com.ihu.escapehub.mission.PuzzleDefinition;
import com.ihu.escapehub.unlock.StageLockedException;
import com.ihu.escapehub.unlock.UnlockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class PuzzleService {

    private final MissionLoader missionLoader;
    private final SolvedPuzzleRepository solvedPuzzleRepository;
    private final EvidenceUnlocker evidenceUnlocker;
    private final PuzzleFactory puzzleFactory;
    private final UnlockService unlockService;

    public PuzzleService(MissionLoader missionLoader,
                         SolvedPuzzleRepository solvedPuzzleRepository,
                         EvidenceUnlocker evidenceUnlocker,
                         PuzzleFactory puzzleFactory) {
        this(missionLoader, solvedPuzzleRepository, evidenceUnlocker, puzzleFactory, null);
    }

    @Autowired
    public PuzzleService(MissionLoader missionLoader,
                         SolvedPuzzleRepository solvedPuzzleRepository,
                         EvidenceUnlocker evidenceUnlocker,
                         PuzzleFactory puzzleFactory,
                         UnlockService unlockService) {
        this.missionLoader = missionLoader;
        this.solvedPuzzleRepository = solvedPuzzleRepository;
        this.evidenceUnlocker = evidenceUnlocker;
        this.puzzleFactory = puzzleFactory;
        this.unlockService = unlockService;
    }

    public PuzzleStatus status(Long teamId, String puzzleId) {
        if (solvedPuzzleRepository.existsByTeamIdAndPuzzleId(teamId, puzzleId)) {
            return PuzzleStatus.SOLVED;
        }
        return PuzzleStatus.UNSOLVED;
    }

    // Σημείωση: Δεν χρησιμοποιείται @Transactional εδώ, γιατί σε περίπτωση DataIntegrityViolationException
    // το transaction θα μαρκαριζόταν ως rollback-only και θα πετούσε UnexpectedRollbackException.
    public PuzzleStatus submit(Long teamId, String puzzleId, String answer) {
        ensureStageUnlocked(teamId, puzzleId);

        PuzzleDefinition definition = findPuzzleDefinition(puzzleId)
                .orElseThrow(() -> new IllegalArgumentException("Ο γρίφος δεν βρέθηκε: " + puzzleId));

        ensurePuzzleUnlocked(teamId, definition);

        Puzzle puzzle = puzzleFactory.create(definition);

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
            evidenceUnlocker.unlock(teamId, definition.evidenceKey());
        }

        return PuzzleStatus.SOLVED;
    }

    private void ensurePuzzleUnlocked(Long teamId, PuzzleDefinition definition) {
        if (unlockService == null || definition.requires() == null || definition.requires().isEmpty()) {
            return;
        }
        if (!unlockService.hasRequiredEvidence(teamId, definition.requires())) {
            throw new StageLockedException("Λείπουν απαιτούμενα στοιχεία για τον γρίφο: " + definition.id());
        }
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