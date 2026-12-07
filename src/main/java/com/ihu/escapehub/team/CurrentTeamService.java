package com.ihu.escapehub.team;

import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserRepository;
import com.vaadin.flow.spring.annotation.VaadinSessionScope;
import com.vaadin.flow.spring.security.AuthenticationContext;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

@Component
@VaadinSessionScope
public class CurrentTeamService {

    private final TeamService teamService;
    private final UserRepository userRepository;
    private final AuthenticationContext authenticationContext;
    private Long selectedTeamId;

    public CurrentTeamService(TeamService teamService,
                              UserRepository userRepository,
                              AuthenticationContext authenticationContext) {
        this.teamService = teamService;
        this.userRepository = userRepository;
        this.authenticationContext = authenticationContext;
    }

    public Optional<User> currentUser() {
        return authenticationContext.getAuthenticatedUser(UserDetails.class)
                .map(UserDetails::getUsername)
                .flatMap(userRepository::findByUsername);
    }

    public List<Team> myTeams() {
        return currentUser()
                .map(teamService::myTeams)
                .orElse(List.of())
                .stream()
                .sorted(Comparator.comparing(Team::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    public Optional<Team> currentTeam() {
        List<Team> teams = myTeams();
        if (selectedTeamId != null) {
            Optional<Team> selected = teams.stream()
                    .filter(team -> selectedTeamId.equals(team.getId()))
                    .findFirst();
            if (selected.isPresent()) {
                return selected;
            }
        }
        return teams.stream().findFirst();
    }

    public Optional<Long> currentTeamId() {
        return currentTeam().map(Team::getId);
    }

    public void select(Long teamId) {
        boolean member = myTeams().stream().anyMatch(team -> team.getId() != null && team.getId().equals(teamId));
        if (!member) {
            throw new IllegalArgumentException("Δεν είσαι μέλος αυτής της ομάδας.");
        }
        selectedTeamId = teamId;
    }
}
