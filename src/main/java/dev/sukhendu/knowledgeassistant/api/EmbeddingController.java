package dev.sukhendu.knowledgeassistant.api;

import dev.sukhendu.knowledgeassistant.model.EmbeddingComparisonRequest;
import dev.sukhendu.knowledgeassistant.model.EmbeddingComparisonResponse;
import dev.sukhendu.knowledgeassistant.model.ScoredCandidate;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/embeddings")
public class EmbeddingController {

    private final EmbeddingModel embeddingModel;

    public EmbeddingController(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    @PostMapping("/compare")
    public EmbeddingComparisonResponse compare(@RequestBody EmbeddingComparisonRequest request) {
        if (request.query() == null || request.query().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Field 'query' must not be blank"
            );
        }

        if (request.candidates() == null || request.candidates().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Field 'candidates' must contain at least one item"
            );
        }

        float[] queryVector = embeddingModel.embed(request.query());

        List<ScoredCandidate> matches = request.candidates().stream()
                .map(candidate -> {
                    float[] candidateVector = embeddingModel.embed(candidate);

                    return new ScoredCandidate(
                            candidate,
                            round(cosineSimilarity(queryVector, candidateVector))
                    );
                })
                .sorted(Comparator.comparingDouble(ScoredCandidate::cosineSimilarity).reversed())
                .toList();

        return new EmbeddingComparisonResponse(
                queryVector.length,
                Arrays.copyOf(queryVector, Math.min(8, queryVector.length)),
                matches
        );
    }

    private static double cosineSimilarity(float[] first, float[] second) {
        if (first.length != second.length) {
            throw new IllegalArgumentException("Vectors must have the same dimension");
        }

        double dotProduct = 0.0;
        double firstMagnitude = 0.0;
        double secondMagnitude = 0.0;

        for (int index = 0; index < first.length; index++) {
            dotProduct += first[index] * second[index];
            firstMagnitude += first[index] * first[index];
            secondMagnitude += second[index] * second[index];
        }

        return dotProduct / (Math.sqrt(firstMagnitude) * Math.sqrt(secondMagnitude));
    }

    private static double round(double value) {
        return Math.round(value * 10_000.0) / 10_000.0;
    }
}
