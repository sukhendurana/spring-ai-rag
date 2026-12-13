package dev.sukhendu.knowledgeassistant.model;

public record Citation(
            String source,
            int chunkNumber,
            double similarityScore
    ) {
    }