package dev.sukhendu.knowledgeassistant.model;

import java.util.List;

public record ChunkPreviewResponse(
                int targetChunkSizeTokens,
                int overlapTokens,
                int chunkCount,
                List<ChunkPreview> chunks
        ) {
        }