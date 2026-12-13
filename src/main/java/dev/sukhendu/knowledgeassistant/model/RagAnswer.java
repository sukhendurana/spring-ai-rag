package dev.sukhendu.knowledgeassistant.model;

import java.util.List;

public record RagAnswer(
            String question,
            String answer,
            boolean grounded,
            List<Citation> citations
    ) {
    }