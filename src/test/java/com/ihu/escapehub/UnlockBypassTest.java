package com.ihu.escapehub;

import com.ihu.escapehub.evidence.EvidenceService;
import com.ihu.escapehub.team.Team;
import com.ihu.escapehub.team.TeamService;
import com.ihu.escapehub.unlock.UnlockService;
import com.ihu.escapehub.unlock.UnlockedStageRepository;
import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@Testcontainers
@Transactional
class UnlockBypassTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private TeamService teamService;

    @Autowired
    private EvidenceService evidenceService;

    @Autowired
    private UnlockService unlockService;

    @Autowired
    private UnlockedStageRepository unlockedStageRepository;

    private Team teamA;
    private Team teamB;

    @BeforeEach
    void setUp() {
        User alice = userService.register("alice_bypass", "secret123");
        User bob = userService.register("bob_bypass", "secret123");

        teamA = teamService.createTeam("Ομάδα Α Bypass", alice);
        teamB = teamService.createTeam("Ομάδα Β Bypass", bob);
    }

    @Test
    @WithMockUser(username = "alice_bypass")
    void unlockFinalStageWithoutEvidenceReturns409AndKeepsStageLocked() throws Exception {
        mockMvc.perform(post("/api/teams/{teamId}/missions/whitby-manuscript/stages/path-final/unlock", teamA.getId()))
                .andExpect(status().isConflict());

        assertFalse(unlockService.isUnlocked(teamA.getId(), "whitby-manuscript", "path-final"));
        assertFalse(unlockedStageRepository.existsByTeamIdAndMissionIdAndStageId(
                teamA.getId(), "whitby-manuscript", "path-final"));
    }

    @Test
    @WithMockUser(username = "alice_bypass")
    void unlockStageForAnotherTeamReturns403Forbidden() throws Exception {
        mockMvc.perform(post("/api/teams/{teamId}/missions/whitby-manuscript/stages/path-book/unlock", teamB.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "alice_bypass")
    void unlockFinalStageWithAllRequiredEvidenceReturns200() throws Exception {
        evidenceService.addEvidence(teamA.getId(), "year-1897-stoker", "1897 & Stoker", "alice_bypass");
        evidenceService.addEvidence(teamA.getId(), "city-dublin", "Dublin", "alice_bypass");
        evidenceService.addEvidence(teamA.getId(), "word-b-raven", "RAVEN", "alice_bypass");
        evidenceService.addEvidence(teamA.getId(), "word-c-night", "NIGHT", "alice_bypass");

        mockMvc.perform(post("/api/teams/{teamId}/missions/whitby-manuscript/stages/path-final/unlock", teamA.getId()))
                .andExpect(status().isOk());

        assertTrue(unlockedStageRepository.existsByTeamIdAndMissionIdAndStageId(
                teamA.getId(), "whitby-manuscript", "path-final"));
    }
}