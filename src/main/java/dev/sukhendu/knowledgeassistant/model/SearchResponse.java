package dev.sukhendu.knowledgeassistant.model;

import java.util.List;

public record SearchResponse(
            String query,
            List<SearchMatch> matches
    ) {
    }