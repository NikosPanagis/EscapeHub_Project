package com.ihu.escapehub.mission;

import com.ihu.escapehub.TestcontainersConfiguration;
import com.ihu.escapehub.progress.MissionProgress;
import com.ihu.escapehub.progress.ProgressService;
import com.ihu.escapehub.team.Team;
import com.ihu.escapehub.team.TeamService;
import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test: κατάλογος + πρόοδος με όλη την εφαρμογή και πραγματική PostgreSQL.
 * Ελέγχει ότι το κουμπί του καταλόγου έχει σωστή βάση: «Ξεκίνα» πριν, «Συνέχισε» μετά.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CatalogIntegrationTest {

    private static final String MISSION_ID = "whitby-manuscript";

    @Autowired UserRepository userRepository;
    @Autowired TeamService teamService;
    @Autowired CatalogService catalogService;
    @Autowired ProgressService progressService;

    private User user;
    private Long teamId;

    @BeforeEach
    void setUp() {
        // Όλα τα integration tests μοιράζονται την ίδια βάση, οπότε μοναδικά ονόματα σε κάθε test.
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        user = userRepository.save(new User("catalog-it-" + suffix, "hash"));
        Team team = teamService.createTeam("Catalog IT " + suffix, user);
        teamId = team.getId();
    }

    @Test
    @DisplayName("Η λίστα αποστολών περιέχει την αποστολή του Whitby")
    void listContainsMission() {
        assertTrue(catalogService.listMissions().stream()
                .anyMatch(mission -> MISSION_ID.equals(mission.id())));
    }

    @Test
    @DisplayName("Πριν την έναρξη: δεν έχει ξεκινήσει και δεν υπάρχει πρόοδος («Ξεκίνα»)")
    void notStartedBeforeStart() {
        assertFalse(progressService.hasStarted(teamId, MISSION_ID));
        assertTrue(progressService.getProgress(teamId, MISSION_ID).isEmpty());
    }

    @Test
    @DisplayName("Η έναρξη δημιουργεί πρόοδο στη βάση")
    void startCreatesProgress() {
        catalogService.start(teamId, MISSION_ID);

        assertTrue(progressService.hasStarted(teamId, MISSION_ID));
        MissionProgress progress = progressService.getProgressForUser(user, teamId, MISSION_ID).orElseThrow();
        assertNotNull(progress.startedAt());
        assertEquals(0, progress.solvedCount());
    }

    @Test
    @DisplayName("Δεύτερη είσοδος: «Συνέχισε» την ίδια αποστολή, χωρίς δεύτερη εγγραφή")
    void secondEntryContinuesSameRun() {
        MissionRun first = catalogService.start(teamId, MISSION_ID);
        MissionRun second = catalogService.start(teamId, MISSION_ID);

        assertTrue(progressService.hasStarted(teamId, MISSION_ID));
        assertEquals(first.getId(), second.getId());
        // Η PostgreSQL κρατά την ώρα με ακρίβεια μικροδευτερολέπτου, η Java με νανοδευτερόλεπτα:
        // συγκρίνουμε σε χιλιοστά για να μη σπάει το test από τη στρογγυλοποίηση.
        assertEquals(first.getStartedAt().truncatedTo(ChronoUnit.MILLIS),
                second.getStartedAt().truncatedTo(ChronoUnit.MILLIS));
    }

    @Test
    @DisplayName("Η πρόοδος μιας ομάδας δεν φαίνεται ως «Συνέχισε» σε άλλη ομάδα")
    void otherTeamHasNotStarted() {
        catalogService.start(teamId, MISSION_ID);

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User other = userRepository.save(new User("catalog-it-other-" + suffix, "hash"));
        Long otherTeamId = teamService.createTeam("Catalog IT other " + suffix, other).getId();

        assertFalse(progressService.hasStarted(otherTeamId, MISSION_ID));
    }

    @Test
    @DisplayName("Άγνωστη αποστολή απορρίπτεται")
    void unknownMissionIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> catalogService.start(teamId, "no-such-mission"));
    }
}
