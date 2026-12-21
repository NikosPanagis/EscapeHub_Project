package com.ihu.escapehub.puzzle;

import com.ihu.escapehub.TestcontainersConfiguration;
import com.ihu.escapehub.evidence.EvidenceEntry;
import com.ihu.escapehub.evidence.EvidenceService;
import com.ihu.escapehub.mission.MissionDefinition;
import com.ihu.escapehub.mission.MissionLoader;
import com.ihu.escapehub.mission.PathDefinition;
import com.ihu.escapehub.mission.PuzzleDefinition;
import com.ihu.escapehub.team.Team;
import com.ihu.escapehub.team.TeamService;
import com.ihu.escapehub.unlock.StageLockedException;
import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Integration test of the cooperative puzzle on a real PostgreSQL (Testcontainers).
 * The mission is a small test mission, so the test does not depend on how C1 is written in the real JSON.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CoopPuzzleIntegrationTest {

    private static final String MISSION_ID = "it-coop-mission";
    private static final String COOP_ID = "IT-C1";
    private static final String LOCKED_COOP_ID = "IT-LOCKED";

    @MockitoBean MissionLoader missionLoader;

    @Autowired UserRepository userRepository;
    @Autowired TeamService teamService;
    @Autowired PuzzleService puzzleService;
    @Autowired EvidenceService evidenceService;
    @Autowired CoopContributionRepository contributionRepository;


    @BeforeEach
    void testMission() {
        PuzzleDefinition coop = new PuzzleDefinition(COOP_ID, "coop", "Ποια λέξη βγαίνει;", "NIGHT",
                "it-word-night", null, 2, List.of("message", "key"), null, null);
        PuzzleDefinition lockedCoop = new PuzzleDefinition(LOCKED_COOP_ID, "coop", "Κλειδωμένος", "NIGHT",
                "it-locked", null, 2, List.of("message", "key"), null, null);

        MissionDefinition mission = new MissionDefinition(MISSION_ID, "IT", "Αποστολή για το test", List.of(
                new PathDefinition("it-open", "Ανοιχτή", List.of(coop)),
                new PathDefinition("it-locked", "Κλειδωμένη", List.of("never-found"), List.of(lockedCoop))));

        when(missionLoader.findAll()).thenReturn(List.of(mission));
        when(missionLoader.findById(MISSION_ID)).thenReturn(Optional.of(mission));
    }

    @Test
    @DisplayName("Δύο διαφορετικοί παίκτες δίνουν από ένα κομμάτι → η απάντηση γίνεται δεκτή")
    void twoDifferentPlayersSolveThePuzzle() {
        User alice = newUser();
        User bob = newUser();
        Long teamId = newTeam(alice, bob);

        assertEquals(PuzzleStatus.WAITING_FOR_TEAM, puzzleService.submit(teamId, alice.getUsername(), COOP_ID, "NIGHT"));

        assertEquals(ContributionResult.ACCEPTED, puzzleService.contribute(teamId, alice.getUsername(), COOP_ID, "message"));
        assertEquals(PuzzleStatus.WAITING_FOR_TEAM, puzzleService.submit(teamId, alice.getUsername(), COOP_ID, "NIGHT"));

        assertEquals(ContributionResult.ACCEPTED, puzzleService.contribute(teamId, bob.getUsername(), COOP_ID, "key"));
        assertEquals(PuzzleStatus.SOLVED, puzzleService.submit(teamId, bob.getUsername(), COOP_ID, "night"));

        assertEquals(List.of(alice.getUsername(), bob.getUsername()), puzzleService.contributors(teamId, COOP_ID));
        EvidenceEntry evidence = evidenceService.listForTeam(teamId).getFirst();
        assertEquals("it-word-night", evidence.getEvidenceKey());
        assertEquals(bob.getUsername(), evidence.getFoundBy());
    }

    @Test
    @DisplayName("Ο ίδιος παίκτης δεν μπορεί να δώσει και τα δύο κομμάτια")
    void samePlayerCannotGiveBothPieces() {
        User alice = newUser();
        Long teamId = newTeam(alice, newUser());

        assertEquals(ContributionResult.ACCEPTED, puzzleService.contribute(teamId, alice.getUsername(), COOP_ID, "message"));
        assertEquals(ContributionResult.ALREADY_CONTRIBUTED, puzzleService.contribute(teamId, alice.getUsername(), COOP_ID, "key"));
        assertEquals(PuzzleStatus.WAITING_FOR_TEAM, puzzleService.submit(teamId, alice.getUsername(), COOP_ID, "NIGHT"));
    }

    @Test
    @DisplayName("Χρήστης εκτός ομάδας δεν μπορεί να συμβάλει")
    void outsiderCannotContribute() {
        Long teamId = newTeam(newUser(), newUser());
        User outsider = newUser();

        assertThrows(AccessDeniedException.class,
                () -> puzzleService.contribute(teamId, outsider.getUsername(), COOP_ID, "message"));
    }

    @Test
    @DisplayName("Δεν δίνεται κομμάτι σε κλειδωμένη διαδρομή")
    void cannotContributeOnLockedPath() {
        User alice = newUser();
        Long teamId = newTeam(alice, newUser());

        assertThrows(StageLockedException.class,
                () -> puzzleService.contribute(teamId, alice.getUsername(), LOCKED_COOP_ID, "message"));
        assertTrue(puzzleService.contributors(teamId, LOCKED_COOP_ID).isEmpty());
    }

    @Test
    @DisplayName("Δύο παίκτες δίνουν το ίδιο κομμάτι ταυτόχρονα → κρατιέται ακριβώς ένα")
    void samePieceAtTheSameTimeIsStoredOnce() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            for (int round = 0; round < 20; round++) {
                User alice = newUser();
                User bob = newUser();
                Long teamId = newTeam(alice, bob);
                CountDownLatch start = new CountDownLatch(1);

                List<Future<ContributionResult>> results = new ArrayList<>();
                for (User player : List.of(alice, bob)) {
                    results.add(pool.submit(() -> {
                        start.await();
                        return puzzleService.contribute(teamId, player.getUsername(), COOP_ID, "message");
                    }));
                }
                start.countDown();

                List<ContributionResult> outcome = new ArrayList<>();
                for (Future<ContributionResult> result : results) {
                    outcome.add(result.get());
                }
                assertTrue(outcome.contains(ContributionResult.ACCEPTED), "round " + round + ": " + outcome);
                assertTrue(outcome.contains(ContributionResult.PIECE_TAKEN), "round " + round + ": " + outcome);
                assertEquals(1, contributionRepository.findByTeamIdAndPuzzleIdOrderByContributedAtAsc(teamId, COOP_ID).size());
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private User newUser() {
        return userRepository.save(new User("it-" + UUID.randomUUID().toString().substring(0, 8), "hash"));
    }

    private Long newTeam(User creator, User member) {
        Team team = teamService.createTeam("IT " + UUID.randomUUID(), creator);
        teamService.joinTeam(team.getId(), member);
        return team.getId();
    }
}
