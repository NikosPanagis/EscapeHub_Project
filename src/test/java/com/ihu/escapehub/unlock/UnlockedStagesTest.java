package com.ihu.escapehub.unlock;

import com.ihu.escapehub.evidence.EvidenceEntry;
import com.ihu.escapehub.evidence.EvidenceService;
import com.ihu.escapehub.mission.MissionDefinition;
import com.ihu.escapehub.mission.MissionLoader;
import com.ihu.escapehub.mission.PathDefinition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UnlockedStagesTest {

    private static final Long TEAM_ID = 1L;
    private static final String MISSION_ID = "whitby";

    @Mock private MissionLoader missionLoader;
    @Mock private EvidenceService evidenceService;
    @Mock private UnlockedStageRepository unlockedStageRepository;

    @InjectMocks private UnlockService unlockService;

    @Test
    @DisplayName("Ανοιχτά είναι όσα δεν ζητούν τίποτα, όσα κέρδισε η ομάδα και όσα έχουν ήδη αποθηκευτεί")
    void returnsOnlyTheOpenStages() {
        MissionDefinition mission = new MissionDefinition(MISSION_ID, "Τίτλος", "Περιγραφή", List.of(
                new PathDefinition("free", "Ελεύθερη", List.of(), List.of()),
                new PathDefinition("earned", "Κερδισμένη", List.of("key-1"), List.of()),
                new PathDefinition("saved", "Αποθηκευμένη", List.of("key-2"), List.of()),
                new PathDefinition("closed", "Κλειστή", List.of("key-3"), List.of())));
        when(missionLoader.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        when(evidenceService.listForTeam(TEAM_ID)).thenReturn(List.of(
                new EvidenceEntry(TEAM_ID, "key-1", "Περιγραφή", "alice", LocalDateTime.now())));
        lenient().when(unlockedStageRepository.existsByTeamIdAndMissionIdAndStageId(TEAM_ID, MISSION_ID, "saved"))
                .thenReturn(true);

        assertEquals(Set.of("free", "earned", "saved"), unlockService.unlockedStages(TEAM_ID, MISSION_ID));
    }

    @Test
    @DisplayName("Άγνωστη αποστολή απορρίπτεται")
    void unknownMissionIsRejected() {
        when(missionLoader.findById("unknown")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> unlockService.unlockedStages(TEAM_ID, "unknown"));
        assertThrows(IllegalArgumentException.class, () -> unlockService.isUnlocked(TEAM_ID, "unknown", "free"));
    }

    @Test
    @DisplayName("Άγνωστη διαδρομή απορρίπτεται")
    void unknownStageIsRejected() {
        MissionDefinition mission = new MissionDefinition(MISSION_ID, "Τίτλος", "Περιγραφή", List.of(
                new PathDefinition("free", "Ελεύθερη", List.of(), List.of())));
        when(missionLoader.findById(MISSION_ID)).thenReturn(Optional.of(mission));

        assertThrows(IllegalArgumentException.class, () -> unlockService.isUnlocked(TEAM_ID, MISSION_ID, "unknown"));
    }
}
