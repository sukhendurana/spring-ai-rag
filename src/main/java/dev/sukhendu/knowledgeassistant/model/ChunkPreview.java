package dev.sukhendu.knowledgeassistant.model;

import java.util.Map;

public record ChunkPreview(
                int number,
                String id,
                int characters,
                String text,
                Map<String, Object> metadata
        ) {
        }