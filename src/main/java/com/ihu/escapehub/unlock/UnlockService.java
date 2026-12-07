package com.ihu.escapehub.unlock;

import com.ihu.escapehub.evidence.EvidenceEntry;
import com.ihu.escapehub.evidence.EvidenceService;
import com.ihu.escapehub.mission.MissionDefinition;
import com.ihu.escapehub.mission.MissionLoader;
import com.ihu.escapehub.mission.PathDefinition;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UnlockService {

    private final MissionLoader missionLoader;
    private final EvidenceService evidenceService;
    private final UnlockedStageRepository unlockedStageRepository;

    public UnlockService(MissionLoader missionLoader,
                         EvidenceService evidenceService,
                         UnlockedStageRepository unlockedStageRepository) {
        this.missionLoader = missionLoader;
        this.evidenceService = evidenceService;
        this.unlockedStageRepository = unlockedStageRepository;
    }

    /**
     * Ελέγχει αν η ομάδα έχει συλλέξει όλα τα απαιτούμενα στοιχεία (requires) για το stageId.
     */
    public boolean isUnlocked(Long teamId, String missionId, String stageId) {
        if (teamId == null) {
            throw new IllegalArgumentException("Η ομάδα είναι υποχρεωτική.");
        }
        MissionDefinition mission = missionLoader.findById(missionId)
                .orElseThrow(() -> new IllegalArgumentException("Άγνωστη αποστολή: " + missionId));

        PathDefinition stage = mission.paths().stream()
                .filter(p -> p.id().equals(stageId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Άγνωστη διαδρομή/στάδιο: " + stageId));

        List<String> requiredKeys = stage.safeRequires();
        if (requiredKeys.isEmpty()) {
            return true;
        }

        Set<String> teamEvidenceKeys = evidenceService.listForTeam(teamId).stream()
                .map(EvidenceEntry::getEvidenceKey)
                .collect(Collectors.toSet());

        return teamEvidenceKeys.containsAll(requiredKeys);
    }

    /**
     * Ξεκλειδώνει ρητά το στάδιο αν πληρούνται οι προϋποθέσεις και το αποθηκεύει στη βάση.
     */
    public void unlock(Long teamId, String missionId, String stageId) {
        if (!isUnlocked(teamId, missionId, stageId)) {
            throw new StageLockedException("Δεν υπάρχουν όλα τα απαιτούμενα στοιχεία για το στάδιο: " + stageId);
        }
        if (!unlockedStageRepository.existsByTeamIdAndMissionIdAndStageId(teamId, missionId, stageId)) {
            unlockedStageRepository.save(new UnlockedStage(teamId, missionId, stageId, LocalDateTime.now()));
        }
    }

    /**
     * Επιστρέφει τα IDs όλων των σταδίων που είναι ανοιχτά για την ομάδα (για την οθόνη του Μίλτου).
     */
    public Set<String> unlockedStages(Long teamId, String missionId) {
        MissionDefinition mission = missionLoader.findById(missionId)
                .orElseThrow(() -> new IllegalArgumentException("Άγνωστη αποστολή: " + missionId));

        Set<String> result = new HashSet<>();
        for (PathDefinition path : mission.paths()) {
            if (isUnlocked(teamId, missionId, path.id())
                    || unlockedStageRepository.existsByTeamIdAndMissionIdAndStageId(teamId, missionId, path.id())) {
                result.add(path.id());
            }
        }
        return result;
    }
}