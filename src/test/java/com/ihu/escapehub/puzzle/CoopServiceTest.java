package com.ihu.escapehub.puzzle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ihu.escapehub.team.Team;
import com.ihu.escapehub.team.TeamRepository;
import com.ihu.escapehub.user.User;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class CoopServiceTest {

    private static final Long TEAM_ID = 1L;

    @Mock
    private CoopContributionRepository contributionRepository;

    @Mock
    private TeamRepository teamRepository;

    private CoopService coopService;
    private final CoopPuzzle puzzle = new CoopPuzzle("C1", "NIGHT", 2, List.of("message", "key"));

    @BeforeEach
    void setUp() {
        coopService = new CoopService(contributionRepository, teamRepository);
    }

    private void teamWithMembers(String... usernames) {
        Team team = new Team("Detectives", new User(usernames[0], "hash"));
        for (int i = 1; i < usernames.length; i++) {
            team.getMembers().add(new User(usernames[i], "hash"));
        }
        when(teamRepository.findById(TEAM_ID)).thenReturn(Optional.of(team));
    }

    private static CoopContribution contribution(String pieceId, String username) {
        return new CoopContribution(TEAM_ID, "C1", pieceId, username, LocalDateTime.now());
    }

    @Test
    void storesFirstPieceOfAPlayer() {
        teamWithMembers("alice", "bob");

        ContributionResult result = coopService.contribute(TEAM_ID, "alice", puzzle, "message");

        assertEquals(ContributionResult.ACCEPTED, result);
        ArgumentCaptor<CoopContribution> saved = ArgumentCaptor.forClass(CoopContribution.class);
        verify(contributionRepository).saveAndFlush(saved.capture());
        assertEquals("alice", saved.getValue().getUsername());
        assertEquals("message", saved.getValue().getPieceId());
        assertEquals("C1", saved.getValue().getPuzzleId());
    }

    @Test
    void samePlayerCannotGiveASecondPiece() {
        teamWithMembers("alice", "bob");
        when(contributionRepository.existsByTeamIdAndPuzzleIdAndUsername(TEAM_ID, "C1", "alice"))
                .thenReturn(true);

        ContributionResult result = coopService.contribute(TEAM_ID, "alice", puzzle, "key");

        assertEquals(ContributionResult.ALREADY_CONTRIBUTED, result);
        verify(contributionRepository, never()).saveAndFlush(any());
    }

    @Test
    void pieceGivenByAnotherPlayerIsRejected() {
        teamWithMembers("alice", "bob");
        when(contributionRepository.existsByTeamIdAndPuzzleIdAndPieceId(TEAM_ID, "C1", "message"))
                .thenReturn(true);

        ContributionResult result = coopService.contribute(TEAM_ID, "bob", puzzle, "message");

        assertEquals(ContributionResult.PIECE_TAKEN, result);
        verify(contributionRepository, never()).saveAndFlush(any());
    }

    @Test
    void unknownPieceIsRejected() {
        teamWithMembers("alice");

        ContributionResult result = coopService.contribute(TEAM_ID, "alice", puzzle, "answer");

        assertEquals(ContributionResult.UNKNOWN_PIECE, result);
        verify(contributionRepository, never()).saveAndFlush(any());
    }

    @Test
    void nonMemberCannotContribute() {
        teamWithMembers("alice", "bob");

        assertThrows(AccessDeniedException.class,
                () -> coopService.contribute(TEAM_ID, "mallory", puzzle, "key"));
        verify(contributionRepository, never()).saveAndFlush(any());
    }

    @Test
    void missingTeamIsRejected() {
        when(teamRepository.findById(TEAM_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> coopService.contribute(TEAM_ID, "alice", puzzle, "key"));
    }

    @Test
    void concurrentSamePieceKeepsFirstAndReportsTaken() {
        // Both checks pass, but another player saves the same piece first: the database rejects ours.
        teamWithMembers("alice", "bob");
        when(contributionRepository.existsByTeamIdAndPuzzleIdAndPieceId(TEAM_ID, "C1", "key"))
                .thenReturn(false, true);
        when(contributionRepository.saveAndFlush(any()))
                .thenThrow(new DataIntegrityViolationException("uk_coop_team_puzzle_piece"));

        ContributionResult result = coopService.contribute(TEAM_ID, "bob", puzzle, "key");

        assertEquals(ContributionResult.PIECE_TAKEN, result);
    }

    @Test
    void concurrentSecondPieceOfSamePlayerReportsAlreadyContributed() {
        teamWithMembers("alice", "bob");
        when(contributionRepository.existsByTeamIdAndPuzzleIdAndUsername(TEAM_ID, "C1", "alice"))
                .thenReturn(false, true);
        when(contributionRepository.saveAndFlush(any()))
                .thenThrow(new DataIntegrityViolationException("uk_coop_team_puzzle_user"));

        ContributionResult result = coopService.contribute(TEAM_ID, "alice", puzzle, "key");

        assertEquals(ContributionResult.ALREADY_CONTRIBUTED, result);
    }

    @Test
    void unexpectedDatabaseErrorIsNotHidden() {
        teamWithMembers("alice");
        when(contributionRepository.saveAndFlush(any()))
                .thenThrow(new DataIntegrityViolationException("other"));

        assertThrows(DataIntegrityViolationException.class,
                () -> coopService.contribute(TEAM_ID, "alice", puzzle, "key"));
    }

    @Test
    void readyAfterTwoDifferentPlayers() {
        when(contributionRepository.findByTeamIdAndPuzzleIdOrderByContributedAtAsc(TEAM_ID, "C1"))
                .thenReturn(List.of(contribution("message", "alice"), contribution("key", "bob")));

        assertTrue(coopService.isReady(TEAM_ID, puzzle));
    }

    @Test
    void notReadyAfterOnePlayer() {
        when(contributionRepository.findByTeamIdAndPuzzleIdOrderByContributedAtAsc(TEAM_ID, "C1"))
                .thenReturn(List.of(contribution("message", "alice")));

        assertFalse(coopService.isReady(TEAM_ID, puzzle));
    }

    @Test
    void contributorsInOrderOfContribution() {
        when(contributionRepository.findByTeamIdAndPuzzleIdOrderByContributedAtAsc(TEAM_ID, "C1"))
                .thenReturn(List.of(contribution("key", "bob"), contribution("message", "alice")));

        assertEquals(List.of("bob", "alice"), coopService.contributors(TEAM_ID, "C1"));
    }

    @Test
    void noContributorsForMissingInput() {
        assertEquals(List.of(), coopService.contributors(null, "C1"));
        assertFalse(coopService.isReady(null, puzzle));
    }
}
