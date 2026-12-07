package com.ihu.escapehub.ui;

import com.ihu.escapehub.team.CurrentTeamService;
import com.ihu.escapehub.team.Team;
import com.ihu.escapehub.team.TeamService;
import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserRepository;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.spring.security.AuthenticationContext;
import jakarta.annotation.security.PermitAll;
import java.util.Optional;
import org.springframework.security.core.userdetails.UserDetails;

@Route(value = "teams", layout = MainLayout.class)
@PageTitle("Ομάδες | EscapeHub")
@PermitAll
public class TeamView extends VerticalLayout {

    private final TeamService teamService;
    private final CurrentTeamService currentTeamService;
    private final Paragraph activeTeamLabel = new Paragraph();
    private Long activeTeamId;
    private final User currentUser;
    private final Grid<Team> myTeamsGrid = new Grid<>(Team.class, false);
    private final Grid<Team> allTeamsGrid = new Grid<>(Team.class, false);

    public TeamView(TeamService teamService, UserRepository userRepository, AuthenticationContext authContext,
                    CurrentTeamService currentTeamService) {
        this.teamService = teamService;
        this.currentTeamService = currentTeamService;

        String username = authContext.getAuthenticatedUser(UserDetails.class)
                .map(UserDetails::getUsername)
                .orElseThrow(() -> new IllegalStateException("Δεν βρέθηκε συνδεδεμένος χρήστης."));

        this.currentUser = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("Ο χρήστης δεν βρέθηκε στη βάση."));

        add(new H2("Ομάδες Παικτών"));
        add(activeTeamLabel);

        // Δημιουργία ομάδας (Issue #10)
        TextField nameField = new TextField("Όνομα ομάδας");
        Button createButton = new Button("Δημιουργία", e -> {
            try {
                teamService.createTeam(nameField.getValue(), currentUser);
                nameField.clear();
                Notification.show("Η ομάδα δημιουργήθηκε!");
                refreshGrids();
            } catch (IllegalArgumentException ex) {
                Notification.show(ex.getMessage());
            }
        });
        add(new HorizontalLayout(nameField, createButton));

        // Λίστα: Οι ομάδες μου (Issue #10 - 3ο κριτήριο αποδοχής)
        add(new H3("Οι ομάδες μου"));
        myTeamsGrid.addColumn(team -> team.isCreator(currentUser)
                ? team.getName() + " (δημιουργός)"
                : team.getName()).setHeader("Όνομα");
        myTeamsGrid.addColumn(team -> team.getCreator().getUsername()).setHeader("Δημιουργός");
        myTeamsGrid.addColumn(team -> team.getMembers().size()).setHeader("Μέλη");
        myTeamsGrid.addComponentColumn(team -> {
            boolean active = team.getId() != null && team.getId().equals(activeTeamId);
            Button playButton = new Button(active ? "Παίζεις με αυτή" : "Παίζω με αυτή", e -> {
                currentTeamService.select(team.getId());
                Notification.show("Τώρα παίζεις με την ομάδα " + team.getName() + ".");
                refreshGrids();
            });
            playButton.setEnabled(!active);
            return playButton;
        }).setHeader("Ενεργή ομάδα");
        add(myTeamsGrid);

        // Λίστα: Όλες οι ομάδες & συμμετοχή (Issue #11)
        add(new H3("Όλες οι ομάδες"));
        allTeamsGrid.addColumn(Team::getName).setHeader("Όνομα");
        allTeamsGrid.addColumn(team -> team.getCreator().getUsername()).setHeader("Δημιουργός");
        allTeamsGrid.addColumn(team -> team.getMembers().size()).setHeader("Μέλη");
        allTeamsGrid.addComponentColumn(team -> {
            Button joinBtn = new Button("Μπες", e -> {
                try {
                    teamService.joinTeam(team.getId(), currentUser);
                    Notification.show("Μπήκες στην ομάδα!");
                    refreshGrids();
                } catch (IllegalArgumentException ex) {
                    Notification.show(ex.getMessage());
                }
            });
            joinBtn.setEnabled(!team.getMembers().contains(currentUser));
            return joinBtn;
        }).setHeader("Ενέργεια");
        add(allTeamsGrid);

        refreshGrids();
    }

    private void refreshGrids() {
        Optional<Team> activeTeam = currentTeamService.currentTeam();
        activeTeamId = activeTeam.map(Team::getId).orElse(null);
        activeTeamLabel.setText(activeTeam
                .map(team -> "Ενεργή ομάδα: " + team.getName())
                .orElse("Δεν έχεις ενεργή ομάδα. Φτιάξε μια ή μπες σε μια από τις παρακάτω."));
        myTeamsGrid.setItems(teamService.myTeams(currentUser));
        allTeamsGrid.setItems(teamService.listTeams());
    }
}