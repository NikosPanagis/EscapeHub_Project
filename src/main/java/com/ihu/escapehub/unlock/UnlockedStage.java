package com.ihu.escapehub.unlock;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "unlocked_stages",
        uniqueConstraints = @UniqueConstraint(columnNames = {"team_id", "mission_id", "stage_id"})
)
public class UnlockedStage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "team_id", nullable = false)
    private Long teamId;

    @Column(name = "mission_id", nullable = false)
    private String missionId;

    @Column(name = "stage_id", nullable = false)
    private String stageId;

    @Column(name = "unlocked_at", nullable = false)
    private LocalDateTime unlockedAt;

    public UnlockedStage() {
    }

    public UnlockedStage(Long teamId, String missionId, String stageId, LocalDateTime unlockedAt) {
        this.teamId = teamId;
        this.missionId = missionId;
        this.stageId = stageId;
        this.unlockedAt = unlockedAt;
    }

    public Long getId() { return id; }
    public Long getTeamId() { return teamId; }
    public String getMissionId() { return missionId; }
    public String getStageId() { return stageId; }
    public LocalDateTime getUnlockedAt() { return unlockedAt; }
}