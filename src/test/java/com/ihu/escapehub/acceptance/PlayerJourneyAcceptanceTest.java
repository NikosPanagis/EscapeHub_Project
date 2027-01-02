package com.ihu.escapehub.acceptance;

import com.ihu.escapehub.TestcontainersConfiguration;
import com.ihu.escapehub.evidence.EvidenceEntry;
import com.ihu.escapehub.evidence.EvidenceService;
import com.ihu.escapehub.mission.CatalogService;
import com.ihu.escapehub.progress.MissionProgress;
import com.ihu.escapehub.progress.ProgressService;
import com.ihu.escapehub.puzzle.ContributionResult;
import com.ihu.escapehub.puzzle.PuzzleService;
import com.ihu.escapehub.puzzle.PuzzleStatus;
import com.ihu.escapehub.team.TeamService;
import com.ihu.escapehub.unlock.StageLockedException;
import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class PlayerJourneyAcceptanceTest {

    private static final String MISSION_ID = "whitby-manuscript";
    private static final String PASSWORD = "secret123";
    private static final String FINAL_CODE = "1897-DUBLIN-RAVEN-NIGHT";
    private static final String PROGRESS_URL = "/api/teams/{teamId}/progress/{missionId}";

    @Autowired private MockMvc mockMvc;
    @Autowired private UserService userService;
    @Autowired private TeamService teamService;
    @Autowired private CatalogService catalogService;
    @Autowired private PuzzleService puzzleService;
    @Autowired private EvidenceService evidenceService;
    @Autowired private ProgressService progressService;

    private User alice;
    private User bob;
    private Long teamId;

    @BeforeEach
    void twoRegisteredPlayersInOneTeam() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        alice = userService.register("alice-" + suffix, PASSWORD);
        bob = userService.register("bob-" + suffix, PASSWORD);
        teamId = teamService.createTeam("Ομάδα " + suffix, alice).getId();
        teamService.joinTeam(teamId, bob);
    }

    @Test
    @DisplayName("Η ομάδα διαλέγει αποστολή από τον κατάλογο και την ξεκινά από το μηδέν")
    void teamPicksAMissionAndStartsIt() {
        assertTrue(catalogService.listMissions().stream().anyMatch(mission -> MISSION_ID.equals(mission.id())));
        assertTrue(progressService.getProgress(teamId, MISSION_ID).isEmpty());

        catalogService.start(teamId, MISSION_ID);

        MissionProgress progress = progressOf(alice);
        assertEquals(0, progress.solvedCount());
        assertEquals(5, progress.totalPuzzles());
    }

    @Test
    @DisplayName("Ο παίκτης απαντά με δικά του λόγια και η σωστή απάντηση γίνεται δεκτή")
    void playerAnswersInOwnWords() {
        catalogService.start(teamId, MISSION_ID);

        PuzzleStatus wrong = solve(alice, "A1", "1898 Stoker");
        PuzzleStatus author = solve(alice, "A1", "bram stoker, 1897");
        PuzzleStatus city = solve(alice, "A2", "δουβλινο");

        assertEquals(PuzzleStatus.UNSOLVED, wrong);
        assertEquals(PuzzleStatus.SOLVED, author);
        assertEquals(PuzzleStatus.SOLVED, city);
    }

    @Test
    @DisplayName("Το τηλεγράφημα λύνεται μόνο αν συνεργαστούν δύο παίκτες")
    void telegramNeedsTwoPlayers() {
        catalogService.start(teamId, MISSION_ID);
        List<String> pieces = puzzleService.findPuzzleDefinition("C1").orElseThrow().safePieces();

        ContributionResult first = puzzleService.contribute(teamId, alice.getUsername(), "C1", pieces.get(0));
        ContributionResult sameAgain = puzzleService.contribute(teamId, alice.getUsername(), "C1", pieces.get(1));
        PuzzleStatus alone = solve(alice, "C1", "NIGHT");
        ContributionResult second = puzzleService.contribute(teamId, bob.getUsername(), "C1", pieces.get(1));
        PuzzleStatus together = solve(alice, "C1", "NIGHT");

        assertEquals(ContributionResult.ACCEPTED, first);
        assertEquals(ContributionResult.ALREADY_CONTRIBUTED, sameAgain);
        assertEquals(PuzzleStatus.WAITING_FOR_TEAM, alone);
        assertEquals(ContributionResult.ACCEPTED, second);
        assertEquals(PuzzleStatus.SOLVED, together);
    }

    @Test
    @DisplayName("Ό,τι βρίσκει ένας παίκτης το βλέπει όλη η ομάδα και συνεχίζει από εκεί")
    void teammateContinuesFromTheSharedJournal() {
        catalogService.start(teamId, MISSION_ID);
        assertEquals(PuzzleStatus.SOLVED, solve(alice, "B1", "3,5,1,4,2"));

        MissionProgress seenByBob = progressOf(bob);
        EvidenceEntry entry = evidenceService.listForTeam(teamId).getFirst();

        assertEquals(List.of("B1"), seenByBob.solvedPuzzleIds());
        assertEquals("word-b-raven", entry.getEvidenceKey());
        assertEquals(alice.getUsername(), entry.getFoundBy());
        assertEquals(PuzzleStatus.SOLVED, solve(bob, "A1", "1897 Stoker"));
        assertEquals(2, progressOf(alice).solvedCount());
    }

    @Test
    @DisplayName("Το χρηματοκιβώτιο ανοίγει μόνο με στοιχεία από όλες τις διαδρομές")
    void vaultOpensOnlyWithEvidenceFromEveryPath() {
        catalogService.start(teamId, MISSION_ID);
        solve(alice, "A1", "1897 Stoker");
        solve(alice, "A2", "Dublin");
        solve(alice, "B1", "3,5,1,4,2");
        assertThrows(StageLockedException.class, () -> solve(alice, "F1", FINAL_CODE));

        List<String> pieces = puzzleService.findPuzzleDefinition("C1").orElseThrow().safePieces();
        puzzleService.contribute(teamId, alice.getUsername(), "C1", pieces.get(0));
        puzzleService.contribute(teamId, bob.getUsername(), "C1", pieces.get(1));
        solve(bob, "C1", "NIGHT");
        PuzzleStatus vault = solve(bob, "F1", FINAL_CODE);

        assertEquals(PuzzleStatus.SOLVED, vault);
        MissionProgress progress = progressOf(alice);
        assertEquals(progress.totalPuzzles(), progress.solvedCount());
    }

    @Test
    @DisplayName("Την πρόοδο της ομάδας τη βλέπουν μόνο τα μέλη της")
    void onlyMembersSeeTheProgressOfTheTeam() throws Exception {
        catalogService.start(teamId, MISSION_ID);
        solve(alice, "B1", "3,5,1,4,2");
        User outsider = userService.register("out-" + UUID.randomUUID().toString().substring(0, 8), PASSWORD);

        mockMvc.perform(get(PROGRESS_URL, teamId, MISSION_ID).with(user(bob.getUsername())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solvedCount").value(1));
        mockMvc.perform(get(PROGRESS_URL, teamId, MISSION_ID).with(user(outsider.getUsername())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(PROGRESS_URL, teamId, MISSION_ID))
                .andExpect(status().isUnauthorized());
    }

    private PuzzleStatus solve(User player, String puzzleId, String answer) {
        return puzzleService.submit(teamId, player.getUsername(), puzzleId, answer);
    }

    private MissionProgress progressOf(User player) {
        return progressService.getProgressForUser(player, teamId, MISSION_ID).orElseThrow();
    }
}
