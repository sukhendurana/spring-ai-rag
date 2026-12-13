package dev.sukhendu.knowledgeassistant.api;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import dev.sukhendu.knowledgeassistant.model.IngestionRequest;
import dev.sukhendu.knowledgeassistant.model.IngestionResponse;
import dev.sukhendu.knowledgeassistant.model.SearchMatch;
import dev.sukhendu.knowledgeassistant.model.SearchResponse;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController {

    private static final String CHUNKER_VERSION = "token-350-overlap-50-v1";

    private final VectorStore vectorStore;

    private final TokenTextSplitter splitter = TokenTextSplitter.builder()
            .withChunkSize(350)
            .withChunkOverlap(50)
            .withMinChunkSizeChars(100)
            .withMinChunkLengthToEmbed(20)
            .withKeepSeparator(true)
            .build();

    public KnowledgeController(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @PostMapping("/documents")
    public IngestionResponse ingest(@RequestBody IngestionRequest request) {
        if (request.source() == null || request.source().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Field 'source' must not be blank"
            );
        }

        if (request.text() == null || request.text().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Field 'text' must not be blank"
            );
        }

        Document sourceDocument = Document.builder()
                .text(request.text())
                .metadata(Map.of(
                        "source", request.source(),
                        "chunkerVersion", CHUNKER_VERSION
                ))
                .build();

        List<Document> rawChunks = splitter.apply(List.of(sourceDocument));

        List<Document> chunksToStore = IntStream.range(0, rawChunks.size())
                .mapToObj(index -> {
                    Document rawChunk = rawChunks.get(index);
                    String chunkText = rawChunk.getText();

                    Map<String, Object> metadata = new HashMap<>(rawChunk.getMetadata());
                    metadata.put("chunkNumber", index + 1);

                    return Document.builder()
                            .id(stableId(request.source(), index, chunkText))
                            .text(chunkText)
                            .metadata(metadata)
                            .build();
                })
                .toList();

        vectorStore.add(chunksToStore);

        return new IngestionResponse(
                request.source(),
                chunksToStore.size(),
                chunksToStore.stream().map(Document::getId).toList()
        );
    }

    @GetMapping("/search")
    public SearchResponse search(@RequestParam("query") String query) {
        if (query.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Query must not be blank"
            );
        }

        List<Document> matches = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(query)
                        .topK(3)
                        .build()
        );

        List<SearchMatch> results = matches.stream()
                .map(document -> new SearchMatch(
                        document.getId(),
                        document.getScore(),
                        document.getText(),
                        document.getMetadata()
                ))
                .toList();

        return new SearchResponse(query, results);
    }

    private static String stableId(String source, int chunkIndex, String chunkText) {
        String identity = source + "|" + chunkIndex + "|" + chunkText;

        return UUID.nameUUIDFromBytes(
                identity.getBytes(StandardCharsets.UTF_8)
        ).toString();
    }
}