package com.ihu.escapehub.mission;

import java.util.List;

public record PathDefinition(
        String id,
        String title,
        List<String> requires,
        List<PuzzleDefinition> puzzles
) {
    public PathDefinition(String id, String title, List<PuzzleDefinition> puzzles) {
        this(id, title, List.of(), puzzles);
    }

    public List<String> safeRequires() {
        return requires == null ? List.of() : requires;
    }
}