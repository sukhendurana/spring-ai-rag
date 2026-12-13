package dev.sukhendu.knowledgeassistant.model;

import java.util.List;

public record EmbeddingComparisonResponse(
            int dimensions,
            float[] vectorPreview,
            List<ScoredCandidate> matches
    ) {
    }