package dev.sukhendu.knowledgeassistant.model;

public record ScoredCandidate(
            String text,
            double cosineSimilarity
    ) {
    }