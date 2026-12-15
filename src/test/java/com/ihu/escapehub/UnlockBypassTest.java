package com.ihu.escapehub;

import com.ihu.escapehub.evidence.EvidenceService;
import com.ihu.escapehub.team.Team;
import com.ihu.escapehub.team.TeamService;
import com.ihu.escapehub.unlock.UnlockService;
import com.ihu.escapehub.unlock.UnlockedStageRepository;
import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserService;
import com.vaadin.flow.server.VaadinService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class UnlockBypassTest {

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

    private RequestPostProcessor vaadinCsrf() {
        return request -> {
            String token = "test-vaadin-csrf-token";
            request.getSession(true).setAttribute(VaadinService.getCsrfTokenAttributeName(), token);
            request.setParameter("v-csrf", token);
            return request;
        };
    }

    @Test
    void unlockStageWithoutLoginRedirectsToLoginAndKeepsStageLocked() throws Exception {
        mockMvc.perform(post("/api/teams/{teamId}/missions/whitby-manuscript/stages/path-final/unlock", teamA.getId())
                        .accept(MediaType.TEXT_HTML)
                        .with(csrf())
                        .with(vaadinCsrf()))
                .andExpect(status().isFound());

        assertFalse(unlockService.isUnlocked(teamA.getId(), "whitby-manuscript", "path-final"));
        assertFalse(unlockedStageRepository.existsByTeamIdAndMissionIdAndStageId(
                teamA.getId(), "whitby-manuscript", "path-final"));
    }

    @Test
    void unlockFinalStageWithoutEvidenceReturns409AndKeepsStageLocked() throws Exception {
        mockMvc.perform(post("/api/teams/{teamId}/missions/whitby-manuscript/stages/path-final/unlock", teamA.getId())
                        .with(user("alice_bypass").roles("USER"))
                        .with(csrf())
                        .with(vaadinCsrf()))
                .andExpect(status().isConflict());

        assertFalse(unlockService.isUnlocked(teamA.getId(), "whitby-manuscript", "path-final"));
        assertFalse(unlockedStageRepository.existsByTeamIdAndMissionIdAndStageId(
                teamA.getId(), "whitby-manuscript", "path-final"));
    }

    @Test
    void unlockStageForAnotherTeamReturns403AndKeepsStageLocked() throws Exception {
        mockMvc.perform(post("/api/teams/{teamId}/missions/whitby-manuscript/stages/path-final/unlock", teamB.getId())
                        .with(user("alice_bypass").roles("USER"))
                        .with(csrf())
                        .with(vaadinCsrf()))
                .andExpect(status().isForbidden());

        assertFalse(unlockService.isUnlocked(teamB.getId(), "whitby-manuscript", "path-final"));
        assertFalse(unlockedStageRepository.existsByTeamIdAndMissionIdAndStageId(
                teamB.getId(), "whitby-manuscript", "path-final"));
    }

    @Test
    void unlockFinalStageWithAllRequiredEvidenceReturns200() throws Exception {
        evidenceService.addEvidence(teamA.getId(), "year-1897-stoker", "1897 & Stoker", "alice_bypass");
        evidenceService.addEvidence(teamA.getId(), "city-dublin", "Dublin", "alice_bypass");
        evidenceService.addEvidence(teamA.getId(), "word-b-raven", "RAVEN", "alice_bypass");
        evidenceService.addEvidence(teamA.getId(), "word-c-night", "NIGHT", "alice_bypass");

        mockMvc.perform(post("/api/teams/{teamId}/missions/whitby-manuscript/stages/path-final/unlock", teamA.getId())
                        .with(user("alice_bypass").roles("USER"))
                        .with(csrf())
                        .with(vaadinCsrf()))
                .andExpect(status().isOk());

        assertTrue(unlockedStageRepository.existsByTeamIdAndMissionIdAndStageId(
                teamA.getId(), "whitby-manuscript", "path-final"));
    }
}