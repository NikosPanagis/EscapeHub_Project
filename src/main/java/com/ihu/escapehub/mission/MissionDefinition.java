package com.ihu.escapehub.mission;

import java.util.List;
import java.util.Map;

public record MissionDefinition(
        String id,
        String title,
        String description,
        List<PathDefinition> paths,
        Map<String, EvidenceDefinition> evidence
) {
    public MissionDefinition(String id, String title, String description, List<PathDefinition> paths) {
        this(id, title, description, paths, Map.of());
    }

    public Map<String, EvidenceDefinition> safeEvidence() {
        return evidence == null ? Map.of() : evidence;
    }
}
