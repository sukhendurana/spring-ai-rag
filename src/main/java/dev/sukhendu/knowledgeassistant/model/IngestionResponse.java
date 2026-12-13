package dev.sukhendu.knowledgeassistant.model;

import java.util.List;

public record IngestionResponse(
            String source,
            int chunksStored,
            List<String> chunkIds
    ) {
    }