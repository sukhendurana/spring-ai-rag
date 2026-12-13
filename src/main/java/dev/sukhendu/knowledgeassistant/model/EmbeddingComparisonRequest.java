package dev.sukhendu.knowledgeassistant.model;

import java.util.List;

public record EmbeddingComparisonRequest(
            String query,
            List<String> candidates
    ) {
    }