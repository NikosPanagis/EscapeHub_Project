package com.ihu.escapehub.mission;

import com.ihu.escapehub.TestcontainersConfiguration;
import com.ihu.escapehub.evidence.EvidenceEntry;
import com.ihu.escapehub.evidence.EvidenceService;
import com.ihu.escapehub.puzzle.PuzzleService;
import com.ihu.escapehub.puzzle.PuzzleStatus;
import com.ihu.escapehub.unlock.StageLockedException;
import com.ihu.escapehub.unlock.UnlockService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class MissionCompletionIntegrationTest {

    @Autowired private PuzzleService puzzleService;
    @Autowired private UnlockService unlockService;
    @Autowired private EvidenceService evidenceService;

    private static final String MISSION_ID = "whitby-manuscript";
    private static final AtomicLong TEAM_SEQ = new AtomicLong(9000L);

    @Test
    void completeMission_orderABC_succeeds() {
        Long teamId = TEAM_SEQ.incrementAndGet();

        solvePathA(teamId);
        solvePathB(teamId);
        solvePathC(teamId);

        assertTrue(unlockService.isUnlocked(teamId, MISSION_ID, "path-final"));
        unlockService.unlock(teamId, MISSION_ID, "path-final");

        PuzzleStatus finalStatus = puzzleService.submit(teamId, "F1", "1897-DUBLIN-RAVEN-NIGHT");
        assertEquals(PuzzleStatus.SOLVED, finalStatus);

        Set<String> keys = teamEvidenceKeys(teamId);
        assertTrue(keys.containsAll(Set.of("year-1897-stoker", "city-dublin")));
        assertTrue(keys.size() >= 4);
    }

    @Test
    void completeMission_orderCAB_succeeds() {
        Long teamId = TEAM_SEQ.incrementAndGet();

        solvePathC(teamId);
        solvePathA(teamId);
        solvePathB(teamId);

        assertTrue(unlockService.isUnlocked(teamId, MISSION_ID, "path-final"));
        unlockService.unlock(teamId, MISSION_ID, "path-final");

        PuzzleStatus finalStatus = puzzleService.submit(teamId, "F1", "1897-DUBLIN-RAVEN-NIGHT");
        assertEquals(PuzzleStatus.SOLVED, finalStatus);
    }

    @Test
    void finalStage_withOnlyOnePath_fails() {
        Long teamId = TEAM_SEQ.incrementAndGet();

        solvePathA(teamId);

        assertFalse(unlockService.isUnlocked(teamId, MISSION_ID, "path-final"));
        assertThrows(StageLockedException.class, () ->
                unlockService.unlock(teamId, MISSION_ID, "path-final")
        );
        assertThrows(StageLockedException.class, () ->
                puzzleService.submit(teamId, "F1", "1897-DUBLIN-RAVEN-NIGHT")
        );
    }

    private void solvePathA(Long teamId) {
        assertThrows(StageLockedException.class, () ->
                puzzleService.submit(teamId, "A2", "Dublin")
        );

        String answerA1 = puzzleService.findPuzzleDefinition("A1")
                .orElseThrow()
                .correctAnswer();
        assertEquals(PuzzleStatus.SOLVED, puzzleService.submit(teamId, "A1", answerA1));
        assertEquals(PuzzleStatus.SOLVED, puzzleService.submit(teamId, "A2", "Dublin"));
    }

    private void solvePathB(Long teamId) {
        String answerB1 = puzzleService.findPuzzleDefinition("B1")
                .orElseThrow()
                .correctAnswer();
        assertEquals(PuzzleStatus.SOLVED, puzzleService.submit(teamId, "B1", answerB1));
    }

    private void solvePathC(Long teamId) {
        String answerC1 = puzzleService.findPuzzleDefinition("C1")
                .orElseThrow()
                .correctAnswer();
        assertEquals(PuzzleStatus.SOLVED, puzzleService.submit(teamId, "C1", answerC1));
    }

    private Set<String> teamEvidenceKeys(Long teamId) {
        return evidenceService.listForTeam(teamId).stream()
                .map(EvidenceEntry::getEvidenceKey)
                .collect(Collectors.toSet());
    }
}
