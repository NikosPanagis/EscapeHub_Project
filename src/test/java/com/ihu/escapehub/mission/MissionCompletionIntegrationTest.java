package com.ihu.escapehub.mission;

import com.ihu.escapehub.TestcontainersConfiguration;
import com.ihu.escapehub.evidence.EvidenceEntry;
import com.ihu.escapehub.evidence.EvidenceService;
import com.ihu.escapehub.progress.ProgressService;
import com.ihu.escapehub.puzzle.ContributionResult;
import com.ihu.escapehub.puzzle.PuzzleService;
import com.ihu.escapehub.puzzle.PuzzleStatus;
import com.ihu.escapehub.team.TeamService;
import com.ihu.escapehub.unlock.StageLockedException;
import com.ihu.escapehub.unlock.UnlockService;
import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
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
    @Autowired private UserRepository userRepository;
    @Autowired private TeamService teamService;
    @Autowired private CatalogService catalogService;
    @Autowired private ProgressService progressService;

    private static final String MISSION_ID = "whitby-manuscript";
    /** Πραγματική ομάδα δύο μελών: ο C1 είναι γρίφος συνεργασίας και θέλει δύο διαφορετικά μέλη. */
    private record TestTeam(Long id, String first, String second) {
    }

    @Test
    void completeMission_orderABC_succeeds() {
        TestTeam team = newTeam();
        Long teamId = team.id();

        solvePathA(teamId);
        solvePathB(teamId);
        solvePathC(team);

        assertTrue(unlockService.isUnlocked(teamId, MISSION_ID, "path-final"));
        unlockService.unlock(teamId, MISSION_ID, "path-final");
        assertNull(progressService.getProgress(teamId, MISSION_ID).orElseThrow().finishedAt());

        PuzzleStatus finalStatus = puzzleService.submit(teamId, "F1", "1897-DUBLIN-RAVEN-NIGHT");
        assertEquals(PuzzleStatus.SOLVED, finalStatus);
        assertNotNull(progressService.getProgress(teamId, MISSION_ID).orElseThrow().finishedAt());

        Set<String> keys = teamEvidenceKeys(teamId);
        assertTrue(keys.containsAll(Set.of("year-1897-stoker", "city-dublin")));
        assertTrue(keys.size() >= 4);
    }

    @Test
    void completeMission_orderCAB_succeeds() {
        TestTeam team = newTeam();
        Long teamId = team.id();

        solvePathC(team);
        solvePathA(teamId);
        solvePathB(teamId);

        assertTrue(unlockService.isUnlocked(teamId, MISSION_ID, "path-final"));
        unlockService.unlock(teamId, MISSION_ID, "path-final");

        PuzzleStatus finalStatus = puzzleService.submit(teamId, "F1", "1897-DUBLIN-RAVEN-NIGHT");
        assertEquals(PuzzleStatus.SOLVED, finalStatus);
    }

    @Test
    void finalStage_withOnlyOnePath_fails() {
        TestTeam team = newTeam();
        Long teamId = team.id();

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

    /**
     * Ο C1 είναι γρίφος συνεργασίας (#25): κάθε μέλος δίνει ένα κομμάτι
     * και μόνο τότε γίνεται δεκτή η απάντηση.
     */
    private void solvePathC(TestTeam team) {
        var c1 = puzzleService.findPuzzleDefinition("C1").orElseThrow();
        List<String> pieces = c1.safePieces();
        assertEquals(2, pieces.size(), "Ο C1 πρέπει να έχει δύο κομμάτια");

        // Χωρίς κομμάτια η απάντηση δεν ελέγχεται καν.
        assertEquals(PuzzleStatus.WAITING_FOR_TEAM,
                puzzleService.submit(team.id(), team.first(), "C1", c1.correctAnswer()));

        assertEquals(ContributionResult.ACCEPTED,
                puzzleService.contribute(team.id(), team.first(), "C1", pieces.get(0)));
        assertEquals(ContributionResult.ACCEPTED,
                puzzleService.contribute(team.id(), team.second(), "C1", pieces.get(1)));

        assertEquals(PuzzleStatus.SOLVED,
                puzzleService.submit(team.id(), team.second(), "C1", c1.correctAnswer()));
    }

    private TestTeam newTeam() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User first = userRepository.save(new User("mc-a-" + suffix, "hash"));
        User second = userRepository.save(new User("mc-b-" + suffix, "hash"));
        Long teamId = teamService.createTeam("MC " + suffix, first).getId();
        teamService.joinTeam(teamId, second);
        catalogService.start(teamId, MISSION_ID); // όπως το κουμπί «Ξεκίνα»
        return new TestTeam(teamId, first.getUsername(), second.getUsername());
    }

    private Set<String> teamEvidenceKeys(Long teamId) {
        return evidenceService.listForTeam(teamId).stream()
                .map(EvidenceEntry::getEvidenceKey)
                .collect(Collectors.toSet());
    }
}
