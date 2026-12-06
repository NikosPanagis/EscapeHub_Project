package com.ihu.escapehub.unlock;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UnlockedStageRepository extends JpaRepository<UnlockedStage, Long> {
    boolean existsByTeamIdAndMissionIdAndStageId(Long teamId, String missionId, String stageId);
    List<UnlockedStage> findByTeamIdAndMissionId(Long teamId, String missionId);
}