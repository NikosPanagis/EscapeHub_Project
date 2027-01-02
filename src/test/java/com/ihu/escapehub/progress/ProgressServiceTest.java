package com.ihu.escapehub.progress;

import com.ihu.escapehub.mission.MissionDefinition;
import com.ihu.escapehub.mission.MissionLoader;
import com.ihu.escapehub.mission.MissionRun;
import com.ihu.escapehub.mission.MissionRunRepository;
import com.ihu.escapehub.mission.PathDefinition;
import com.ihu.escapehub.mission.PuzzleDefinition;
import com.ihu.escapehub.puzzle.SolvedPuzzleRepository;
import com.ihu.escapehub.team.Team;
import com.ihu.escapehub.team.TeamService;
import com.ihu.escapehub.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProgressServiceTest {

    private static final Long TEAM_ID = 5L;
    private static final String MISSION_ID = "whitby";

    @Mock MissionLoader missionLoader;
    @Mock MissionRunRepository missionRunRepository;
    @Mock SolvedPuzzleRepository solvedPuzzleRepository;
    @Mock TeamService teamService;

    @InjectMocks ProgressService progressService;

    // ---------- βοηθητικά ----------

    /** Αποστολή με 2 διαδρομές: A (A1, A2) και B (B1) → 3 γρίφοι συνολικά. */
    private MissionDefinition missionWithThreePuzzles() {
        PathDefinition pathA = new PathDefinition("A", "Το βιβλίο", List.of(puzzle("A1"), puzzle("A2")));
        PathDefinition pathB = new PathDefinition("B", "Ο συγγραφέας", List.of(puzzle("B1")));
        return new MissionDefinition(MISSION_ID, "Το Χαμένο Χειρόγραφο", "περιγραφή", List.of(pathA, pathB));
    }

    /** Ψεύτικος γρίφος: μας ενδιαφέρει μόνο το id του. */
    private PuzzleDefinition puzzle(String id) {
        PuzzleDefinition p = mock(PuzzleDefinition.class);
        lenient().when(p.id()).thenReturn(id);
        return p;
    }

    // ---------- hasStarted ----------

    @Test
    @DisplayName("Ομάδα χωρίς έναρξη → hasStarted = false")
    void hasStartedFalseWhenNoRun() {
        when(missionRunRepository.findByTeamIdAndMissionId(TEAM_ID, MISSION_ID)).thenReturn(Optional.empty());

        assertFalse(progressService.hasStarted(TEAM_ID, MISSION_ID));
    }

    @Test
    @DisplayName("Ομάδα με έναρξη → hasStarted = true")
    void hasStartedTrueWhenRunExists() {
        when(missionRunRepository.findByTeamIdAndMissionId(TEAM_ID, MISSION_ID))
                .thenReturn(Optional.of(new MissionRun(TEAM_ID, MISSION_ID, Instant.now())));

        assertTrue(progressService.hasStarted(TEAM_ID, MISSION_ID));
    }

    // ---------- getProgress ----------

    @Test
    @DisplayName("Λυμένος γρίφος εμφανίζεται στην πρόοδο, οι άλυτοι όχι")
    void progressContainsSolvedPuzzle() {
        Instant started = Instant.parse("2026-12-08T10:00:00Z");
        MissionDefinition mission = missionWithThreePuzzles();
        when(missionLoader.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        when(missionRunRepository.findByTeamIdAndMissionId(TEAM_ID, MISSION_ID))
                .thenReturn(Optional.of(new MissionRun(TEAM_ID, MISSION_ID, started)));
        when(solvedPuzzleRepository.existsByTeamIdAndPuzzleId(TEAM_ID, "A1")).thenReturn(true);
        // A2 και B1: το mock επιστρέφει false από μόνο του

        MissionProgress progress = progressService.getProgress(TEAM_ID, MISSION_ID).orElseThrow();

        assertEquals(List.of("A1"), progress.solvedPuzzleIds());
        assertEquals(1, progress.solvedCount());
        assertEquals(3, progress.totalPuzzles());
        assertEquals(started, progress.startedAt());
        assertNull(progress.finishedAt());
    }

    @Test
    @DisplayName("Ομάδα που δεν ξεκίνησε → κενή πρόοδος")
    void progressEmptyWhenNotStarted() {
        MissionDefinition mission = missionWithThreePuzzles();
        when(missionLoader.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        when(missionRunRepository.findByTeamIdAndMissionId(TEAM_ID, MISSION_ID)).thenReturn(Optional.empty());

        assertTrue(progressService.getProgress(TEAM_ID, MISSION_ID).isEmpty());
    }

    @Test
    @DisplayName("Άγνωστη αποστολή → σφάλμα")
    void unknownMissionThrows() {
        when(missionLoader.findById("ανύπαρκτη")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> progressService.getProgress(TEAM_ID, "ανύπαρκτη"));
    }

    // ---------- finishIfComplete ----------

    /** Ομάδα που ξεκίνησε την αποστολή και έλυσε τους γρίφους που δίνονται. */
    private MissionRun startedRunWithSolved(String... solvedIds) {
        MissionDefinition mission = missionWithThreePuzzles();
        MissionRun run = new MissionRun(TEAM_ID, MISSION_ID, Instant.parse("2026-12-26T10:00:00Z"));
        when(missionLoader.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        when(missionRunRepository.findByTeamIdAndMissionId(TEAM_ID, MISSION_ID)).thenReturn(Optional.of(run));
        for (String id : solvedIds) {
            when(solvedPuzzleRepository.existsByTeamIdAndPuzzleId(TEAM_ID, id)).thenReturn(true);
        }
        return run;
    }

    @Test
    @DisplayName("Όλοι οι γρίφοι λυμένοι → γράφεται η ώρα λήξης")
    void finishesWhenAllSolved() {
        MissionRun run = startedRunWithSolved("A1", "A2", "B1");

        progressService.finishIfComplete(TEAM_ID, MISSION_ID);

        assertNotNull(run.getFinishedAt());
        verify(missionRunRepository).save(run);
    }

    @Test
    @DisplayName("Ένας άλυτος γρίφος → η αποστολή μένει ανοιχτή")
    void staysOpenWhenOneIsUnsolved() {
        MissionRun run = startedRunWithSolved("A1", "A2");

        progressService.finishIfComplete(TEAM_ID, MISSION_ID);

        assertNull(run.getFinishedAt());
        verify(missionRunRepository, never()).save(any());
    }

    @Test
    @DisplayName("Δεύτερη κλήση → η ώρα λήξης δεν αλλάζει")
    void secondCallKeepsFirstFinishTime() {
        MissionRun run = startedRunWithSolved("A1", "A2", "B1");
        progressService.finishIfComplete(TEAM_ID, MISSION_ID);
        Instant first = run.getFinishedAt();

        progressService.finishIfComplete(TEAM_ID, MISSION_ID);

        assertEquals(first, run.getFinishedAt());
        verify(missionRunRepository, times(1)).save(run);
    }

    // ---------- getProgressForUser ----------

    @Test
    @DisplayName("Μη μέλος της ομάδας → NotTeamMemberException, χωρίς καμία ανάγνωση προόδου")
    void nonMemberIsRejected() {
        User stranger = new User("xenos", "hash");
        when(teamService.myTeams(stranger)).thenReturn(List.of());

        assertThrows(NotTeamMemberException.class,
                () -> progressService.getProgressForUser(stranger, TEAM_ID, MISSION_ID));
        verifyNoInteractions(missionRunRepository, solvedPuzzleRepository);
    }

    @Test
    @DisplayName("Μέλος της ομάδας → παίρνει την πρόοδο")
    void memberGetsProgress() {
        User member = new User("nikos", "hash");
        Team team = mock(Team.class);
        when(team.getId()).thenReturn(TEAM_ID);
        when(teamService.myTeams(member)).thenReturn(List.of(team));
        MissionDefinition mission = missionWithThreePuzzles();
        when(missionLoader.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        when(missionRunRepository.findByTeamIdAndMissionId(TEAM_ID, MISSION_ID))
                .thenReturn(Optional.of(new MissionRun(TEAM_ID, MISSION_ID, Instant.now())));

        assertTrue(progressService.getProgressForUser(member, TEAM_ID, MISSION_ID).isPresent());
    }
}