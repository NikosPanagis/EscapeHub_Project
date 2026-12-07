package com.ihu.escapehub.team;

import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserRepository;
import com.vaadin.flow.spring.security.AuthenticationContext;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrentTeamServiceTest {

    @Mock
    private TeamService teamService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuthenticationContext authenticationContext;

    @Mock
    private UserDetails userDetails;

    private CurrentTeamService currentTeamService;
    private User miltos;

    @BeforeEach
    void setUp() {
        currentTeamService = new CurrentTeamService(teamService, userRepository, authenticationContext);
        miltos = new User("miltos", "hash123");
    }

    private void loggedInAsMiltos() {
        when(authenticationContext.getAuthenticatedUser(UserDetails.class)).thenReturn(Optional.of(userDetails));
        when(userDetails.getUsername()).thenReturn("miltos");
        when(userRepository.findByUsername("miltos")).thenReturn(Optional.of(miltos));
    }

    private Team team(long id, String name) {
        Team team = new Team(name, miltos);
        ReflectionTestUtils.setField(team, "id", id);
        return team;
    }

    @Test
    void noLoggedInUser_hasNoTeam() {
        when(authenticationContext.getAuthenticatedUser(UserDetails.class)).thenReturn(Optional.empty());

        assertTrue(currentTeamService.currentTeam().isEmpty());
    }

    @Test
    void userWithoutTeams_hasNoTeam() {
        loggedInAsMiltos();
        when(teamService.myTeams(miltos)).thenReturn(List.of());

        assertTrue(currentTeamService.currentTeamId().isEmpty());
    }

    @Test
    void withoutSelection_returnsTeamWithSmallestId() {
        loggedInAsMiltos();
        when(teamService.myTeams(miltos)).thenReturn(List.of(team(7L, "Owls"), team(3L, "Foxes")));

        assertEquals(Optional.of(3L), currentTeamService.currentTeamId());
    }

    @Test
    void selectedTeam_isRemembered() {
        loggedInAsMiltos();
        when(teamService.myTeams(miltos)).thenReturn(List.of(team(3L, "Foxes"), team(7L, "Owls")));

        currentTeamService.select(7L);

        assertEquals("Owls", currentTeamService.currentTeam().orElseThrow().getName());
    }

    @Test
    void selectingTeamYouAreNotIn_isRejected() {
        loggedInAsMiltos();
        when(teamService.myTeams(miltos)).thenReturn(List.of(team(3L, "Foxes")));

        assertThrows(IllegalArgumentException.class, () -> currentTeamService.select(99L));
        assertEquals(Optional.of(3L), currentTeamService.currentTeamId());
    }

    @Test
    void selectedTeamYouLeft_fallsBackToFirstTeam() {
        loggedInAsMiltos();
        when(teamService.myTeams(miltos))
                .thenReturn(List.of(team(3L, "Foxes"), team(7L, "Owls")))
                .thenReturn(List.of(team(3L, "Foxes")));

        currentTeamService.select(7L);

        assertEquals(Optional.of(3L), currentTeamService.currentTeamId());
    }
}
