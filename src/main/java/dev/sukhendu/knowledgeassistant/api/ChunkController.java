package dev.sukhendu.knowledgeassistant.api;

import dev.sukhendu.knowledgeassistant.model.ChunkPreview;
import dev.sukhendu.knowledgeassistant.model.ChunkPreviewResponse;
import dev.sukhendu.knowledgeassistant.model.ChunkRequest;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.ai.document.Document;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

@RestController
@RequestMapping("/api/chunks")
public class ChunkController {

    private static final int CHUNK_SIZE_TOKENS = 120;
    private  static final int CHUNK_OVERLAP_TOKENS = 20;

    private final TokenTextSplitter splitter = TokenTextSplitter.builder()
            .withChunkSize(CHUNK_SIZE_TOKENS)
            .withChunkOverlap(CHUNK_OVERLAP_TOKENS)
            .withMinChunkSizeChars(80)
            .withMinChunkLengthToEmbed(10)
            .withKeepSeparator(true)
            .build();

    @PostMapping("/preview")
    public ChunkPreviewResponse preview(@RequestBody ChunkRequest request) {
        if (request.text() == null || request.text().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Field 'text' must not be blank"
            );
        }

        Document sourceDocument = Document.builder()
                .text(request.text())
                .metadata(Map.of("source", "manual-preview"))
                .build();

        List<Document> chunks = splitter.apply(List.of(sourceDocument));

        List<ChunkPreview> previews = IntStream.range(0, chunks.size())
                .mapToObj(index -> {
                    Document chunk = chunks.get(index);
                    String text = chunk.getText();

                    return new ChunkPreview(
                            index + 1,
                            chunk.getId(),
                            text.length(),
                            text,
                            chunk.getMetadata()
                    );
                })
                .toList();

        return new ChunkPreviewResponse(
                CHUNK_SIZE_TOKENS,
                CHUNK_OVERLAP_TOKENS,
                previews.size(),
                previews
        );
    }
}
