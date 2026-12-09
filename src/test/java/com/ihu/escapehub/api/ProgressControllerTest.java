package com.ihu.escapehub.api;

import com.ihu.escapehub.progress.MissionProgress;
import com.ihu.escapehub.progress.NotTeamMemberException;
import com.ihu.escapehub.progress.ProgressService;
import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProgressController.class)
class ProgressControllerTest {

    private static final String URL = "/api/teams/10/progress/whitby-manuscript";

    @Autowired MockMvc mockMvc;

    @MockitoBean ProgressService progressService;
    @MockitoBean UserRepository userRepository;

    @Test
    @WithMockUser(username = "nikos")
    @DisplayName("Μέλος της ομάδας → 200 με την πρόοδο σε JSON")
    void memberGetsProgress() throws Exception {
        User nikos = new User("nikos", "hash");
        MissionProgress progress = new MissionProgress("whitby-manuscript",
                Instant.parse("2026-12-10T10:00:00Z"), null, List.of("B1"), 1, 5);

        when(userRepository.findByUsername("nikos")).thenReturn(Optional.of(nikos));
        when(progressService.getProgressForUser(nikos, 10L, "whitby-manuscript"))
                .thenReturn(Optional.of(progress));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solvedCount").value(1))
                .andExpect(jsonPath("$.solvedPuzzleIds[0]").value("B1"))
                .andExpect(jsonPath("$.totalPuzzles").value(5));
    }

    @Test
    @WithMockUser(username = "xenos")
    @DisplayName("Μη μέλος → 403")
    void nonMemberGetsForbidden() throws Exception {
        User xenos = new User("xenos", "hash");

        when(userRepository.findByUsername("xenos")).thenReturn(Optional.of(xenos));
        when(progressService.getProgressForUser(xenos, 10L, "whitby-manuscript"))
                .thenThrow(new NotTeamMemberException(10L));

        mockMvc.perform(get(URL))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "nikos")
    @DisplayName("Η ομάδα δεν έχει ξεκινήσει → 404")
    void notStartedGetsNotFound() throws Exception {
        User nikos = new User("nikos", "hash");

        when(userRepository.findByUsername("nikos")).thenReturn(Optional.of(nikos));
        when(progressService.getProgressForUser(nikos, 10L, "whitby-manuscript"))
                .thenReturn(Optional.empty());

        mockMvc.perform(get(URL))
                .andExpect(status().isNotFound());
    }
}