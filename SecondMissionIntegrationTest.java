package com.ihu.escapehub.mission;

import com.ihu.escapehub.TestcontainersConfiguration;
import com.ihu.escapehub.evidence.EvidenceEntry;
import com.ihu.escapehub.evidence.EvidenceService;
import com.ihu.escapehub.puzzle.PuzzleService;
import com.ihu.escapehub.puzzle.PuzzleStatus;
import com.ihu.escapehub.team.TeamService;
import com.ihu.escapehub.unlock.StageLockedException;
import com.ihu.escapehub.unlock.UnlockService;
import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class SecondMissionIntegrationTest {

    private static final String MISSION_ID = "villa-diodati";

    @Autowired private PuzzleService puzzleService;
    @Autowired private UnlockService unlockService;
    @Autowired private EvidenceService evidenceService;
    @Autowired private UserRepository userRepository;
    @Autowired private TeamService teamService;

    @Test
    void secondMissionCanBePlayedToTheEnd() {
        Long teamId = newTeam();

        assertThrows(StageLockedException.class, () -> puzzleService.submit(teamId, "M2-F1", "1818-LAKE"));

        assertEquals(PuzzleStatus.SOLVED, puzzleService.submit(teamId, "M2-A1", "1818"));
        assertFalse(unlockService.isUnlocked(teamId, MISSION_ID, "m2-path-final"));

        assertEquals(PuzzleStatus.UNSOLVED, puzzleService.submit(teamId, "M2-B1", "1,2,3,4"));
        assertEquals(PuzzleStatus.SOLVED, puzzleService.submit(teamId, "M2-B1", "3,2,1,4"));
        assertTrue(unlockService.isUnlocked(teamId, MISSION_ID, "m2-path-final"));

        assertEquals(PuzzleStatus.SOLVED, puzzleService.submit(teamId, "M2-F1", "1818-LAKE"));

        List<String> journal = evidenceService.listForTeam(teamId).stream()
                .map(EvidenceEntry::getDescription)
                .toList();
        assertTrue(journal.contains("Το έτος του βιβλίου: 1818 (Frankenstein)"));
        assertTrue(journal.contains("Η λέξη του ημερολογίου του γιατρού: LAKE"));
    }

    private Long newTeam() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User player = userRepository.save(new User("m2-" + suffix, "hash"));
        return teamService.createTeam("M2 " + suffix, player).getId();
    }
}
