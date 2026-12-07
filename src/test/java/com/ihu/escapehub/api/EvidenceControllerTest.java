package com.ihu.escapehub.api;

import com.ihu.escapehub.evidence.EvidenceEntry;
import com.ihu.escapehub.evidence.EvidenceService;
import com.ihu.escapehub.team.Team;
import com.ihu.escapehub.team.TeamRepository;
import com.ihu.escapehub.unlock.StageLockedException;
import com.ihu.escapehub.unlock.UnlockService;
import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EvidenceController.class)
class EvidenceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TeamRepository teamRepository;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private EvidenceService evidenceService;

    @MockitoBean
    private UnlockService unlockService;

    @Test
    @WithMockUser(username = "zisis")
    void listEvidenceForMemberReturnsTeamEvidence() throws Exception {
        User zisis = new User("zisis", "hash");
        ReflectionTestUtils.setField(zisis, "id", 1L);
        Team team = new Team("TeamA", zisis);
        EvidenceEntry entry = new EvidenceEntry(10L, "key-1", "Περιγραφή", "zisis", LocalDateTime.now());

        when(userRepository.findByUsername("zisis")).thenReturn(Optional.of(zisis));
        when(teamRepository.findById(10L)).thenReturn(Optional.of(team));
        when(evidenceService.listForTeam(10L)).thenReturn(List.of(entry));

        mockMvc.perform(get("/api/teams/10/evidence"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].evidenceKey").value("key-1"));
    }

    @Test
    @WithMockUser(username = "zisis")
    void unlockWithoutRequiredEvidenceReturnsConflict() throws Exception {
        User zisis = new User("zisis", "hash");
        ReflectionTestUtils.setField(zisis, "id", 1L);
        Team team = new Team("TeamA", zisis);

        when(userRepository.findByUsername("zisis")).thenReturn(Optional.of(zisis));
        when(teamRepository.findById(10L)).thenReturn(Optional.of(team));
        doThrow(new StageLockedException("Locked")).when(unlockService).unlock(10L, "whitby", "path-final");

        mockMvc.perform(post("/api/teams/10/missions/whitby/stages/path-final/unlock")
                        .with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(username = "intruder")
    void unlockByNonMemberReturnsForbidden() throws Exception {
        User owner = new User("zisis", "hash");
        ReflectionTestUtils.setField(owner, "id", 1L);
        User intruder = new User("intruder", "hash");
        ReflectionTestUtils.setField(intruder, "id", 2L);
        Team team = new Team("TeamA", owner);

        when(userRepository.findByUsername("intruder")).thenReturn(Optional.of(intruder));
        when(teamRepository.findById(10L)).thenReturn(Optional.of(team));

        mockMvc.perform(post("/api/teams/10/missions/whitby/stages/path-final/unlock")
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }
}