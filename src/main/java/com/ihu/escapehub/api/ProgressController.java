package com.ihu.escapehub.api;

import com.ihu.escapehub.progress.MissionProgress;
import com.ihu.escapehub.progress.NotTeamMemberException;
import com.ihu.escapehub.progress.ProgressService;
import com.ihu.escapehub.user.User;
import com.ihu.escapehub.user.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/teams/{teamId}")
@Tag(name = "Πρόοδος", description = "Πρόοδος ομάδας σε αποστολή")
public class ProgressController {

    private final ProgressService progressService;
    private final UserRepository userRepository;

    public ProgressController(ProgressService progressService, UserRepository userRepository) {
        this.progressService = progressService;
        this.userRepository = userRepository;
    }

    @GetMapping("/progress/{missionId}")
    @Operation(summary = "Πρόοδος ομάδας σε αποστολή",
            description = "Λυμένοι γρίφοι, ώρα έναρξης, σύνολο γρίφων και ώρα λήξης (finishedAt, κενή μέχρι να λυθούν όλοι οι γρίφοι). Μόνο για μέλη της ομάδας.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Η πρόοδος της ομάδας"),
            @ApiResponse(responseCode = "403", description = "Ο χρήστης δεν είναι μέλος της ομάδας"),
            @ApiResponse(responseCode = "404", description = "Η ομάδα δεν έχει ξεκινήσει την αποστολή"),
            @ApiResponse(responseCode = "400", description = "Η αποστολή δεν υπάρχει")
    })
    public ResponseEntity<MissionProgress> getProgress(@PathVariable Long teamId,
                                                       @PathVariable String missionId) {
        User user = getAuthenticatedUser();
        return progressService.getProgressForUser(user, teamId, missionId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    private User getAuthenticatedUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null) {
            throw new AccessDeniedException("Απαιτείται σύνδεση.");
        }
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new AccessDeniedException("Άγνωστος χρήστης."));
    }

    // ---------- εξαιρέσεις → κωδικοί HTTP ----------

    @ExceptionHandler({NotTeamMemberException.class, AccessDeniedException.class})
    public ResponseEntity<Object> handleForbidden(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Object> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage()));
    }
}