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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgressRulesTest {

    private static final Long TEAM_ID = 5L;
    private static final String MISSION_ID = "whitby";

    @Mock private MissionLoader missionLoader;
    @Mock private MissionRunRepository missionRunRepository;
    @Mock private SolvedPuzzleRepository solvedPuzzleRepository;
    @Mock private TeamService teamService;
    @Mock private Team otherTeam;

    @InjectMocks private ProgressService progressService;

    @Test
    @DisplayName("Μέλος μόνο άλλης ομάδας δεν βλέπει την πρόοδο")
    void memberOfAnotherTeamIsRejected() {
        User bob = new User("bob", "hash");
        when(otherTeam.getId()).thenReturn(9L);
        when(teamService.myTeams(bob)).thenReturn(List.of(otherTeam));

        assertThrows(NotTeamMemberException.class,
                () -> progressService.getProgressForUser(bob, TEAM_ID, MISSION_ID));
    }

    @Test
    @DisplayName("Διαδρομή χωρίς γρίφους δεν μετράει στην πρόοδο")
    void pathWithoutPuzzlesIsSkipped() {
        PuzzleDefinition puzzle = new PuzzleDefinition("A1", "text", "Ερώτηση", "σωστό", "key-1");
        MissionDefinition mission = new MissionDefinition(MISSION_ID, "Τίτλος", "Περιγραφή", List.of(
                new PathDefinition("no-list", "Χωρίς λίστα", null),
                new PathDefinition("path-a", "Διαδρομή", List.of(puzzle))));
        when(missionLoader.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        when(missionRunRepository.findByTeamIdAndMissionId(TEAM_ID, MISSION_ID))
                .thenReturn(Optional.of(new MissionRun(TEAM_ID, MISSION_ID, Instant.now())));

        assertEquals(1, progressService.getProgress(TEAM_ID, MISSION_ID).orElseThrow().totalPuzzles());
    }
}
