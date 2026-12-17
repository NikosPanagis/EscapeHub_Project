package com.ihu.escapehub.progress;

import com.ihu.escapehub.TestcontainersConfiguration;
import com.ihu.escapehub.mission.CatalogService;
import com.ihu.escapehub.puzzle.PuzzleService;
import com.ihu.escapehub.puzzle.PuzzleStatus;
import com.ihu.escapehub.team.Team;
import com.ihu.escapehub.team.TeamService;
import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test: όλη η εφαρμογή + πραγματική PostgreSQL (Testcontainers).
 * Αποδεικνύει ότι η πρόοδος αποθηκεύεται στη βάση και δεν χάνεται (ΛΑ-09).
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ProgressIntegrationTest {

    private static final String MISSION_ID = "whitby-manuscript";

    @Autowired UserRepository userRepository;
    @Autowired TeamService teamService;
    @Autowired CatalogService catalogService;
    @Autowired PuzzleService puzzleService;
    @Autowired ProgressService progressService;

    @Test
    @DisplayName("Η πρόοδος αποθηκεύεται στη βάση και ξαναδιαβάζεται ίδια")
    void progressIsPersistedAndReloaded() {
        // Given: πραγματικός χρήστης και ομάδα, αποθηκευμένοι στη βάση
        User user = userRepository.save(new User("it-nikos", "hash"));
        Team team = teamService.createTeam("IT Ομάδα", user);
        Long teamId = team.getId();

        // When: η ομάδα ξεκινά την αποστολή και λύνει τον γρίφο B1
        catalogService.start(teamId, MISSION_ID);
        PuzzleStatus status = puzzleService.submit(teamId, "B1", "3,5,1,4,2");

        // Then: ο γρίφος λύθηκε και η αποστολή φαίνεται ξεκινημένη
        assertEquals(PuzzleStatus.SOLVED, status);
        assertTrue(progressService.hasStarted(teamId, MISSION_ID));

        MissionProgress first = progressService.getProgressForUser(user, teamId, MISSION_ID).orElseThrow();
        assertTrue(first.solvedPuzzleIds().contains("B1"));
        assertEquals(1, first.solvedCount());
        assertNotNull(first.startedAt());

        // «Ξαναφόρτωση»: νέα ανάγνωση από τη βάση → ακριβώς η ίδια πρόοδος
        MissionProgress reloaded = progressService.getProgressForUser(user, teamId, MISSION_ID).orElseThrow();
        assertEquals(first, reloaded);
    }
}