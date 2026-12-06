package com.ihu.escapehub.api;

import com.ihu.escapehub.evidence.EvidenceService;
import com.ihu.escapehub.team.Team;
import com.ihu.escapehub.team.TeamRepository;
import com.ihu.escapehub.unlock.StageLockedException;
import com.ihu.escapehub.unlock.UnlockService;
import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/teams/{teamId}")
public class EvidenceController {

    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final EvidenceService evidenceService;
    private final UnlockService unlockService;

    public EvidenceController(TeamRepository teamRepository,
                              UserRepository userRepository,
                              EvidenceService evidenceService,
                              UnlockService unlockService) {
        this.teamRepository = teamRepository;
        this.userRepository = userRepository;
        this.evidenceService = evidenceService;
        this.unlockService = unlockService;
    }

    public record AddEvidenceRequest(String evidenceKey, String description) {}

    @PostMapping("/evidence")
    public ResponseEntity<Object> addEvidence(
            @PathVariable Long teamId,
            @RequestBody AddEvidenceRequest request) {

        User user = getAuthenticatedUser();
        verifyTeamMembership(teamId, user);

        evidenceService.addEvidence(teamId, request.evidenceKey(), request.description(), user.getUsername());
        return ResponseEntity.ok(Map.of("status", "added", "evidenceKey", request.evidenceKey()));
    }

    @PostMapping("/missions/{missionId}/stages/{stageId}/unlock")
    public ResponseEntity<Object> unlockStage(
            @PathVariable Long teamId,
            @PathVariable String missionId,
            @PathVariable String stageId) {

        User user = getAuthenticatedUser();
        verifyTeamMembership(teamId, user);

        unlockService.unlock(teamId, missionId, stageId);
        return ResponseEntity.ok(Map.of("status", "unlocked", "stageId", stageId));
    }

    private User getAuthenticatedUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null) {
            throw new AccessDeniedException("Απαιτείται σύνδεση.");
        }
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new AccessDeniedException("Άγνωστος χρήστης."));
    }

    private void verifyTeamMembership(Long teamId, User user) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException("Η ομάδα δεν βρέθηκε: " + teamId));

        boolean isMember = team.getMembers().stream()
                .anyMatch(m -> m.getId().equals(user.getId()));
        if (!isMember) {
            throw new AccessDeniedException("Δεν είσαι μέλος αυτής της ομάδας.");
        }
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(StageLockedException.class)
    public ResponseEntity<Object> handleStageLocked(StageLockedException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Object> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage()));
    }
}