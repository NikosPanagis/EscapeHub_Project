package com.ihu.escapehub.progress;

import com.ihu.escapehub.mission.MissionDefinition;
import com.ihu.escapehub.mission.MissionLoader;
import com.ihu.escapehub.mission.MissionRunRepository;
import com.ihu.escapehub.mission.PuzzleDefinition;
import com.ihu.escapehub.puzzle.SolvedPuzzleRepository;
import com.ihu.escapehub.team.TeamService;
import com.ihu.escapehub.user.User;
import org.springframework.stereotype.Service;
import java.time.Instant;

import java.util.List;
import java.util.Optional;

@Service
public class ProgressService {

    private final MissionLoader missionLoader;
    private final MissionRunRepository missionRunRepository;
    private final SolvedPuzzleRepository solvedPuzzleRepository;
    private final TeamService teamService;

    public ProgressService(MissionLoader missionLoader,
                           MissionRunRepository missionRunRepository,
                           SolvedPuzzleRepository solvedPuzzleRepository,
                           TeamService teamService) {
        this.missionLoader = missionLoader;
        this.missionRunRepository = missionRunRepository;
        this.solvedPuzzleRepository = solvedPuzzleRepository;
        this.teamService = teamService;
    }

    /** Έχει ξεκινήσει η ομάδα αυτή την αποστολή; (για «Συνέχισε» / «Ξεκίνα») */
    public boolean hasStarted(Long teamId, String missionId) {
        return missionRunRepository.findByTeamIdAndMissionId(teamId, missionId).isPresent();
    }

    /**
     * Η πρόοδος της ομάδας στην αποστολή.
     * Κενό Optional αν η ομάδα δεν έχει ξεκινήσει ακόμα.
     */
    public Optional<MissionProgress> getProgress(Long teamId, String missionId) {
        MissionDefinition mission = missionLoader.findById(missionId)
                .orElseThrow(() -> new IllegalArgumentException("Η αποστολή δεν υπάρχει: " + missionId));

        return missionRunRepository.findByTeamIdAndMissionId(teamId, missionId)
                .map(run -> {
                    List<String> allPuzzleIds = puzzleIdsOf(mission);
                    List<String> solvedIds = allPuzzleIds.stream()
                            .filter(puzzleId -> solvedPuzzleRepository.existsByTeamIdAndPuzzleId(teamId, puzzleId))
                            .toList();
                    return new MissionProgress(
                            missionId,
                            run.getStartedAt(),
                            run.getFinishedAt(),
                            solvedIds,
                            solvedIds.size(),
                            allPuzzleIds.size());
                });
    }

    /** Αν λύθηκαν όλοι οι γρίφοι, γράφει την ώρα λήξης. Αλλιώς δεν κάνει τίποτα. */
    public void finishIfComplete(Long teamId, String missionId) {
        getProgress(teamId, missionId)
                .filter(p -> p.finishedAt() == null && p.solvedCount() == p.totalPuzzles())
                .flatMap(p -> missionRunRepository.findByTeamIdAndMissionId(teamId, missionId))
                .ifPresent(run -> {
                    run.markFinished(Instant.now());
                    missionRunRepository.save(run);
                });
    }

    /** Όπως η getProgress, αλλά πρώτα ελέγχει ότι ο χρήστης είναι μέλος της ομάδας. */
    public Optional<MissionProgress> getProgressForUser(User user, Long teamId, String missionId) {
        ensureMember(user, teamId);
        return getProgress(teamId, missionId);
    }

    private void ensureMember(User user, Long teamId) {
        boolean isMember = teamService.myTeams(user).stream()
                .anyMatch(team -> team.getId().equals(teamId));
        if (!isMember) {
            throw new NotTeamMemberException(teamId);
        }
    }

    /** Όλα τα ids γρίφων της αποστολής, από όλες τις διαδρομές. */
    private static List<String> puzzleIdsOf(MissionDefinition mission) {
        if (mission.paths() == null) {
            return List.of();
        }
        return mission.paths().stream()
                .filter(path -> path.puzzles() != null)
                .flatMap(path -> path.puzzles().stream())
                .map(PuzzleDefinition::id)
                .toList();
    }
}