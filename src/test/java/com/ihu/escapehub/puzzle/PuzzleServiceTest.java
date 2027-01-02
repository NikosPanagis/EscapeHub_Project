package com.ihu.escapehub.puzzle;

import com.ihu.escapehub.mission.MissionDefinition;
import com.ihu.escapehub.mission.MissionLoader;
import com.ihu.escapehub.mission.PathDefinition;
import com.ihu.escapehub.mission.PuzzleDefinition;
import com.ihu.escapehub.unlock.StageLockedException;
import com.ihu.escapehub.unlock.UnlockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PuzzleServiceTest {

    @Mock
    private MissionLoader missionLoader;

    @Mock
    private SolvedPuzzleRepository repository;

    @Mock
    private EvidenceUnlocker evidenceUnlocker;

    @Mock
    private UnlockService unlockService;

    @Mock
    private CoopService coopService;

    private PuzzleService puzzleService;

    @BeforeEach
    void setUp() {
        puzzleService = new PuzzleService(missionLoader, repository, evidenceUnlocker, new PuzzleFactory());
    }

    private PuzzleDefinition sampleDefinition(String type) {
        return new PuzzleDefinition(
                "p1",
                type,
                "Ποιος έγραψε τον Δράκουλα;",
                "Bram Stoker",
                "diary_page_1"
        );
    }

    private void stubPuzzleInLoader(PuzzleDefinition puzzleDef) {
        PathDefinition path = new PathDefinition("path1", "Διαδρομή 1", List.of(puzzleDef));
        MissionDefinition mission = new MissionDefinition("m1", "Αποστολή 1", "Περιγραφή", List.of(path));
        when(missionLoader.findAll()).thenReturn(List.of(mission));
    }

    @Test
    void fullStateTransitionFromUnsolvedToSolved() {
        stubPuzzleInLoader(sampleDefinition("text"));
        AtomicBoolean solved = new AtomicBoolean(false);

        when(repository.existsByTeamIdAndPuzzleId(1L, "p1")).thenAnswer(inv -> solved.get());
        when(repository.save(any(SolvedPuzzle.class))).thenAnswer(inv -> {
            solved.set(true);
            return inv.getArgument(0);
        });

        // 1. Αρχική κατάσταση: UNSOLVED
        assertEquals(PuzzleStatus.UNSOLVED, puzzleService.status(1L, "p1"));

        // 2. Λάθος απάντηση: παραμένει UNSOLVED
        assertEquals(PuzzleStatus.UNSOLVED, puzzleService.submit(1L, "p1", "λάθος"));
        assertEquals(PuzzleStatus.UNSOLVED, puzzleService.status(1L, "p1"));
        verifyNoInteractions(evidenceUnlocker);

        // 3. Σωστή απάντηση: μεταβαίνει σε SOLVED και ξεκλειδώνει το στοιχείο
        assertEquals(PuzzleStatus.SOLVED, puzzleService.submit(1L, "p1", "Bram Stoker"));
        assertEquals(PuzzleStatus.SOLVED, puzzleService.status(1L, "p1"));
        verify(evidenceUnlocker, times(1)).unlock(1L, "diary_page_1", null);
    }

    @Test
    void missionIdOfFindsTheMissionThatContainsThePuzzle() {
        stubPuzzleInLoader(sampleDefinition("text"));

        assertEquals(java.util.Optional.of("m1"), puzzleService.missionIdOf("p1"));
    }

    @Test
    void missionIdOfIsEmptyForUnknownPuzzle() {
        stubPuzzleInLoader(sampleDefinition("text"));

        assertTrue(puzzleService.missionIdOf("δεν-υπάρχει").isEmpty());
    }

    @Test
    void wrongAnswerReturnsUnsolvedAndDoesNotUnlock() {
        stubPuzzleInLoader(sampleDefinition("text"));
        when(repository.existsByTeamIdAndPuzzleId(1L, "p1")).thenReturn(false);

        PuzzleStatus status = puzzleService.submit(1L, "p1", "λάθος");

        assertEquals(PuzzleStatus.UNSOLVED, status);
        verify(repository, never()).save(any());
        verifyNoInteractions(evidenceUnlocker);
    }

    @Test
    void correctAnswerSavesAndUnlocksEvidenceOnce() {
        stubPuzzleInLoader(sampleDefinition("text"));
        when(repository.existsByTeamIdAndPuzzleId(1L, "p1")).thenReturn(false);

        PuzzleStatus status = puzzleService.submit(1L, "p1", "bram stoker");

        assertEquals(PuzzleStatus.SOLVED, status);
        verify(repository, times(1)).save(any(SolvedPuzzle.class));
        verify(evidenceUnlocker, times(1)).unlock(1L, "diary_page_1", null);
    }

    @Test
    void alreadySolvedReturnsSolvedWithoutDuplicateUnlock() {
        stubPuzzleInLoader(sampleDefinition("text"));
        when(repository.existsByTeamIdAndPuzzleId(1L, "p1")).thenReturn(true);

        PuzzleStatus status = puzzleService.submit(1L, "p1", "Bram Stoker");

        assertEquals(PuzzleStatus.SOLVED, status);
        verify(repository, never()).save(any());
        verifyNoInteractions(evidenceUnlocker);
    }

    @Test
    void concurrentSubmissionHandlesConstraintViolationGracefully() {
        stubPuzzleInLoader(sampleDefinition("text"));
        when(repository.existsByTeamIdAndPuzzleId(1L, "p1")).thenReturn(false, true);
        when(repository.save(any(SolvedPuzzle.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate key"));

        PuzzleStatus status = puzzleService.submit(1L, "p1", "Bram Stoker");

        assertEquals(PuzzleStatus.SOLVED, status);
        verifyNoInteractions(evidenceUnlocker);
    }

    @Test
    void genuineDatabaseConstraintViolationRethrowsException() {
        stubPuzzleInLoader(sampleDefinition("text"));
        when(repository.existsByTeamIdAndPuzzleId(1L, "p1")).thenReturn(false, false);
        when(repository.save(any(SolvedPuzzle.class)))
                .thenThrow(new DataIntegrityViolationException("Not null violation"));

        assertThrows(DataIntegrityViolationException.class, () ->
                puzzleService.submit(1L, "p1", "Bram Stoker")
        );
        verifyNoInteractions(evidenceUnlocker);
    }

    @Test
    void unknownPuzzleIdThrowsException() {
        stubPuzzleInLoader(sampleDefinition("text"));

        assertThrows(IllegalArgumentException.class, () ->
                puzzleService.submit(1L, "unknown_id", "Bram Stoker")
        );
        verifyNoInteractions(repository, evidenceUnlocker);
    }

    @Test
    void unknownPuzzleTypeThrowsException() {
        stubPuzzleInLoader(sampleDefinition("unknown_type"));

        assertThrows(IllegalArgumentException.class, () ->
                puzzleService.submit(1L, "p1", "test")
        );
        verifyNoInteractions(repository, evidenceUnlocker);
    }

    @Test
    void submitWhenPuzzleRequiresNotMetThrowsStageLockedException() {
        PuzzleDefinition puzzleA2 = mock(PuzzleDefinition.class);
        when(puzzleA2.id()).thenReturn("A2");
        when(puzzleA2.requires()).thenReturn(List.of("year-1897-stoker"));

        PathDefinition path = new PathDefinition("path-a", "Διαδρομή Α", List.of(puzzleA2));
        MissionDefinition mission = new MissionDefinition("m1", "Αποστολή 1", "Περιγραφή", List.of(path));
        when(missionLoader.findAll()).thenReturn(List.of(mission));
        when(unlockService.isUnlocked(1L, "m1", "path-a")).thenReturn(true);
        when(unlockService.hasRequiredEvidence(1L, List.of("year-1897-stoker"))).thenReturn(false);

        PuzzleService serviceWithUnlock = new PuzzleService(
                missionLoader, repository, evidenceUnlocker, new PuzzleFactory(), unlockService, null, null
        );

        assertThrows(StageLockedException.class, () ->
                serviceWithUnlock.submit(1L, "A2", "Dublin")
        );
        verifyNoInteractions(repository, evidenceUnlocker);
    }

    // --- Cooperative puzzle (C1) ---

    private PuzzleService coopAwareService() {
        return new PuzzleService(missionLoader, repository, evidenceUnlocker, new PuzzleFactory(), null, coopService, null);
    }

    private PuzzleDefinition coopDefinition() {
        return new PuzzleDefinition("c1", "coop", "Ποια λέξη βγαίνει;", "NIGHT", "word-c-night",
                null, 2, List.of("message", "key"), null, null);
    }
    @Test
    void coopCorrectAnswerIsRejectedUntilTeamIsReady() {
        stubPuzzleInLoader(coopDefinition());
        when(coopService.isReady(eq(1L), any(CoopPuzzle.class))).thenReturn(false);

        assertEquals(PuzzleStatus.WAITING_FOR_TEAM, coopAwareService().submit(1L, "c1", "NIGHT"));
        verify(repository, never()).save(any());
        verifyNoInteractions(evidenceUnlocker);
    }

    @Test
    void coopWrongAnswerBeforeReadyAlsoWaitsSoTheAnswerIsNotRevealed() {
        stubPuzzleInLoader(coopDefinition());
        when(coopService.isReady(eq(1L), any(CoopPuzzle.class))).thenReturn(false);

        assertEquals(PuzzleStatus.WAITING_FOR_TEAM, coopAwareService().submit(1L, "c1", "λάθος"));
    }

    @Test
    void coopCorrectAnswerSolvesWhenTeamIsReady() {
        stubPuzzleInLoader(coopDefinition());
        when(coopService.isReady(eq(1L), any(CoopPuzzle.class))).thenReturn(true);
        when(repository.existsByTeamIdAndPuzzleId(1L, "c1")).thenReturn(false);

        assertEquals(PuzzleStatus.SOLVED, coopAwareService().submit(1L, "c1", "night"));
        verify(repository).save(any(SolvedPuzzle.class));
        verify(evidenceUnlocker).unlock(1L, "word-c-night", null);
    }

    @Test
    void coopWrongAnswerWhenTeamIsReadyStaysUnsolved() {
        stubPuzzleInLoader(coopDefinition());
        when(coopService.isReady(eq(1L), any(CoopPuzzle.class))).thenReturn(true);
        when(repository.existsByTeamIdAndPuzzleId(1L, "c1")).thenReturn(false);

        assertEquals(PuzzleStatus.UNSOLVED, coopAwareService().submit(1L, "c1", "DAY"));
        verifyNoInteractions(evidenceUnlocker);
    }

    @Test
    void coopPuzzleStaysClosedWithoutCoopService() {
        stubPuzzleInLoader(coopDefinition());

        // The short constructor has no CoopService, so nobody can prove the cooperation happened.
        assertEquals(PuzzleStatus.WAITING_FOR_TEAM, puzzleService.submit(1L, "c1", "NIGHT"));
        verifyNoInteractions(repository, evidenceUnlocker);
    }

    @Test
    void submitWhenPuzzleRequiresMetSolvesAndUnlocksEvidence() {
        PuzzleDefinition puzzleA2 = mock(PuzzleDefinition.class);
        when(puzzleA2.id()).thenReturn("A2");
        when(puzzleA2.type()).thenReturn("text");
        when(puzzleA2.correctAnswer()).thenReturn("Dublin");
        when(puzzleA2.evidenceKey()).thenReturn("city-dublin");
        when(puzzleA2.requires()).thenReturn(List.of("year-1897-stoker"));

        PathDefinition path = new PathDefinition("path-a", "Διαδρομή Α", List.of(puzzleA2));
        MissionDefinition mission = new MissionDefinition("m1", "Αποστολή 1", "Περιγραφή", List.of(path));
        when(missionLoader.findAll()).thenReturn(List.of(mission));
        when(unlockService.isUnlocked(1L, "m1", "path-a")).thenReturn(true);
        when(unlockService.hasRequiredEvidence(1L, List.of("year-1897-stoker"))).thenReturn(true);
        when(repository.existsByTeamIdAndPuzzleId(1L, "A2")).thenReturn(false);

        PuzzleService serviceWithUnlock = new PuzzleService(
                missionLoader, repository, evidenceUnlocker, new PuzzleFactory(), unlockService, null, null
        );

        PuzzleStatus status = serviceWithUnlock.submit(1L, "A2", "Dublin");

        assertEquals(PuzzleStatus.SOLVED, status);
        verify(repository, times(1)).save(any(SolvedPuzzle.class));
        verify(evidenceUnlocker, times(1)).unlock(1L, "city-dublin", null);
    }

    @Test
    void solverIsRecordedInEvidenceJournal() {
        stubPuzzleInLoader(sampleDefinition("text"));
        when(repository.existsByTeamIdAndPuzzleId(1L, "p1")).thenReturn(false);

        assertEquals(PuzzleStatus.SOLVED, puzzleService.submit(1L, "alice", "p1", "Bram Stoker"));
        verify(evidenceUnlocker).unlock(1L, "diary_page_1", "alice");
    }

    @Test
    void contributeLoadsTheCoopPuzzleAndPassesItToCoopService() {
        stubPuzzleInLoader(coopDefinition());
        when(coopService.contribute(eq(1L), eq("alice"), any(CoopPuzzle.class), eq("message")))
                .thenReturn(ContributionResult.ACCEPTED);

        assertEquals(ContributionResult.ACCEPTED, coopAwareService().contribute(1L, "alice", "c1", "message"));
    }

    @Test
    void contributeToNonCoopPuzzleIsRejected() {
        stubPuzzleInLoader(sampleDefinition("text"));

        assertThrows(IllegalArgumentException.class,
                () -> coopAwareService().contribute(1L, "alice", "p1", "message"));
        verifyNoInteractions(coopService);
    }

    @Test
    void contributeToUnknownPuzzleIsRejected() {
        stubPuzzleInLoader(coopDefinition());

        assertThrows(IllegalArgumentException.class,
                () -> coopAwareService().contribute(1L, "alice", "nope", "message"));
        verifyNoInteractions(coopService);
    }
}