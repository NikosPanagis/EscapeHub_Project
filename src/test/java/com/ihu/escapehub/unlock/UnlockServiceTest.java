package com.ihu.escapehub.unlock;

import com.ihu.escapehub.evidence.EvidenceEntry;
import com.ihu.escapehub.evidence.EvidenceService;
import com.ihu.escapehub.mission.MissionDefinition;
import com.ihu.escapehub.mission.MissionLoader;
import com.ihu.escapehub.mission.PathDefinition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UnlockServiceTest {

    @Mock
    private MissionLoader missionLoader;

    @Mock
    private EvidenceService evidenceService;

    @Mock
    private UnlockedStageRepository unlockedStageRepository;

    @InjectMocks
    private UnlockService unlockService;

    @BeforeEach
    void setUp() {
        PathDefinition openPath = new PathDefinition("path-open", "Ανοιχτή Διαδρομή", List.of(), List.of());
        PathDefinition lockedPath = new PathDefinition("path-final", "Τελικό Βήμα", List.of("key-1", "key-2"), List.of());

        MissionDefinition mission = new MissionDefinition(
                "whitby",
                "Το Χαμένο Χειρόγραφο",
                "Περιγραφή",
                List.of(openPath, lockedPath)
        );
        when(missionLoader.findById("whitby")).thenReturn(Optional.of(mission));
    }

    @Test
    void emptyRequiresIsAlwaysUnlocked() {
        assertTrue(unlockService.isUnlocked(1L, "whitby", "path-open"));
    }

    @Test
    void missingOneEvidenceKeepsStageLocked() {
        EvidenceEntry entry1 = new EvidenceEntry(1L, "key-1", "Περιγραφή 1", "zisis", LocalDateTime.now());
        when(evidenceService.listForTeam(1L)).thenReturn(List.of(entry1));

        assertFalse(unlockService.isUnlocked(1L, "whitby", "path-final"));
        assertThrows(StageLockedException.class, () -> unlockService.unlock(1L, "whitby", "path-final"));
        verify(unlockedStageRepository, never()).save(any());
    }

    @Test
    void allRequiredEvidencesUnlockStage() {
        EvidenceEntry entry1 = new EvidenceEntry(1L, "key-1", "Περιγραφή 1", "zisis", LocalDateTime.now());
        EvidenceEntry entry2 = new EvidenceEntry(1L, "key-2", "Περιγραφή 2", "zisis", LocalDateTime.now());
        when(evidenceService.listForTeam(1L)).thenReturn(List.of(entry1, entry2));
        when(unlockedStageRepository.existsByTeamIdAndMissionIdAndStageId(1L, "whitby", "path-final")).thenReturn(false);

        assertTrue(unlockService.isUnlocked(1L, "whitby", "path-final"));
        unlockService.unlock(1L, "whitby", "path-final");

        verify(unlockedStageRepository).save(any(UnlockedStage.class));
    }
}