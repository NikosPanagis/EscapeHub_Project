package com.ihu.escapehub;

import com.ihu.escapehub.team.Team;
import com.ihu.escapehub.team.TeamRepository;
import com.ihu.escapehub.team.TeamService;
import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
@Transactional
class UserTeamIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private UserService userService;

    @Autowired
    private TeamService teamService;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void registerUsersCreateAndJoinTeamPersistsMembersInDatabase() {
        User creator = userService.register("giorgos_it", "pass1234");
        assertNotNull(creator.getId());
        assertTrue(passwordEncoder.matches("pass1234", creator.getPasswordHash()));

        Team team = teamService.createTeam("Οι Ερευνητές IT", creator);
        assertNotNull(team.getId());

        User teammate = userService.register("maria_it", "pass5678");
        teamService.joinTeam(team.getId(), teammate);

        Team savedTeam = teamRepository.findById(team.getId()).orElseThrow();
        assertEquals(2, savedTeam.getMembers().size());
        assertTrue(savedTeam.getMembers().stream().anyMatch(u -> u.getUsername().equals("giorgos_it")));
        assertTrue(savedTeam.getMembers().stream().anyMatch(u -> u.getUsername().equals("maria_it")));
    }

    @Test
    void duplicateUsernameRegistrationIsRejected() {
        userService.register("unique_user_it", "pass1234");

        assertThrows(IllegalArgumentException.class,
                () -> userService.register("unique_user_it", "otherpass"));
    }
}