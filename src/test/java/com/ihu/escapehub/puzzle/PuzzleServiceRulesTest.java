package com.ihu.escapehub.puzzle;

import com.ihu.escapehub.mission.MissionDefinition;
import com.ihu.escapehub.mission.MissionLoader;
import com.ihu.escapehub.mission.PathDefinition;
import com.ihu.escapehub.mission.PuzzleDefinition;
import com.ihu.escapehub.unlock.StageLockedException;
import com.ihu.escapehub.unlock.UnlockService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PuzzleServiceRulesTest {

    private static final Long TEAM_ID = 1L;
    private static final PuzzleDefinition OPEN_PUZZLE =
            new PuzzleDefinition("open-puzzle", "text", "Ερώτηση", "σωστό", "key-open");
    private static final PuzzleDefinition LOCKED_COOP = new PuzzleDefinition("locked-coop", "coop", "Ερώτηση",
            "NIGHT", "key-coop", null, 2, List.of("message", "key"), null, null);

    @Mock private MissionLoader missionLoader;
    @Mock private SolvedPuzzleRepository solvedPuzzleRepository;
    @Mock private EvidenceUnlocker evidenceUnlocker;
    @Mock private UnlockService unlockService;
    @Mock private CoopService coopService;
    @Spy private PuzzleFactory puzzleFactory = new PuzzleFactory();

    @InjectMocks private PuzzleService puzzleService;

    @Test
    @DisplayName("Σε κλειδωμένη διαδρομή δεν δίνεται κομμάτι συνεργασίας")
    void contributeOnLockedPathIsRejected() {
        when(missionLoader.findAll()).thenReturn(List.of(missionWithOpenAndLockedPath()));
        when(unlockService.isUnlocked(TEAM_ID, "m1", "path-locked")).thenReturn(false);

        assertThrows(StageLockedException.class,
                () -> puzzleService.contribute(TEAM_ID, "alice", "locked-coop", "message"));
        verifyNoInteractions(coopService);
    }

    @Test
    @DisplayName("Μια άλλη κλειδωμένη διαδρομή δεν εμποδίζει γρίφο ανοιχτής διαδρομής")
    void lockedPathDoesNotBlockPuzzleOfOpenPath() {
        when(missionLoader.findAll()).thenReturn(List.of(missionWithOpenAndLockedPath()));
        when(unlockService.isUnlocked(TEAM_ID, "m1", "path-open")).thenReturn(true);

        assertEquals(PuzzleStatus.UNSOLVED, puzzleService.submit(TEAM_ID, "alice", "open-puzzle", "λάθος"));
    }

    @Test
    @DisplayName("Η οθόνη μαθαίνει ποιοι έχουν δώσει κομμάτι")
    void contributorsAreReturned() {
        when(coopService.contributors(TEAM_ID, "locked-coop")).thenReturn(List.of("alice", "bob"));

        assertEquals(List.of("alice", "bob"), puzzleService.contributors(TEAM_ID, "locked-coop"));
    }

    @Test
    @DisplayName("Πρώτος διαθέσιμος γρίφος: αγνοούνται αποστολές και διαδρομές χωρίς γρίφους")
    void firstAvailablePuzzleSkipsEmptyMissionsAndPaths() {
        MissionDefinition withoutPaths = new MissionDefinition("m0", "Κενή", "Περιγραφή", null);
        MissionDefinition mission = new MissionDefinition("m1", "Αποστολή", "Περιγραφή", List.of(
                new PathDefinition("no-list", "Χωρίς λίστα", null),
                new PathDefinition("empty", "Κενή", List.of()),
                new PathDefinition("path-open", "Ανοιχτή", List.of(OPEN_PUZZLE))));
        when(missionLoader.findAll()).thenReturn(List.of(withoutPaths, mission));

        assertEquals(Optional.of(OPEN_PUZZLE), puzzleService.getFirstAvailablePuzzle());
    }

    private static MissionDefinition missionWithOpenAndLockedPath() {
        return new MissionDefinition("m1", "Αποστολή", "Περιγραφή", List.of(
                new PathDefinition("path-open", "Ανοιχτή", List.of(OPEN_PUZZLE)),
                new PathDefinition("path-locked", "Κλειδωμένη", List.of("key-missing"), List.of(LOCKED_COOP))));
    }
}
