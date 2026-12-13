package dev.sukhendu.knowledgeassistant.model;

import java.util.Map;

public record SearchMatch(
            String id,
            Double similarityScore,
            String text,
            Map<String, Object> metadata
    ) {
    }