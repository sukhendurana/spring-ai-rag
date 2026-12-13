# Spring AI Knowledge Assistant

A Spring Boot application for experimenting with retrieval-augmented generation (RAG). It splits submitted text into chunks, creates embeddings with Ollama, stores them in Qdrant, and returns the most similar chunks for a natural-language query.

## Requirements

- Java 21
- Docker Desktop
- [Ollama](https://ollama.com/) with the models used by this project:

  ```bash
  ollama pull qwen3:4b
  ollama pull nomic-embed-text
  ```

- `jq` for the formatted examples below (optional)

The application expects Ollama on its default local address and Qdrant on `localhost:6334` (gRPC). Its HTTP API uses port `8080`; Qdrant's HTTP API uses port `6333`.

## Run locally

Start Docker Desktop, then start Qdrant from the project directory:

```bash
cd ~/Developer/knowledge-assistant
mkdir -p qdrant_storage

docker run --rm --name knowledge-qdrant \
  -p 6333:6333 \
  -p 6334:6334 \
  -v "$PWD/qdrant_storage:/qdrant/storage" \
  qdrant/qdrant
```

Keep this terminal open while using the application. The bind mount stores Qdrant data under `qdrant_storage/` on your machine. In another terminal, confirm Qdrant is responding:

```bash
docker ps
curl -s http://localhost:6333 | jq
```

Build and run the Spring Boot application:

```bash
./mvnw clean verify
./mvnw spring-boot:run
```

Ollama must be running locally and the models above must be available before calling the application endpoints.

## Try document ingestion and search

In another terminal, add a few example documents:

```bash
jq -n \
  --arg source "actuator.md" \
  --arg text "Spring Boot Actuator provides health endpoints. The health endpoint reports whether the application and its configured dependencies are available." \
  '{source: $source, text: $text}' \
  | curl -s -X POST http://localhost:8080/api/knowledge/documents \
      -H "Content-Type: application/json" \
      --data-binary @- \
  | jq

jq -n \
  --arg source "java-records.md" \
  --arg text "Java records are concise immutable data carriers. They automatically provide accessors, equals, hashCode, and toString methods." \
  '{source: $source, text: $text}' \
  | curl -s -X POST http://localhost:8080/api/knowledge/documents \
      -H "Content-Type: application/json" \
      --data-binary @- \
  | jq

jq -n \
  --arg source "cake.md" \
  --arg text "Chocolate cake is made by combining flour, cocoa powder, sugar, eggs, and butter before baking in a preheated oven." \
  '{source: $source, text: $text}' \
  | curl -s -X POST http://localhost:8080/api/knowledge/documents \
      -H "Content-Type: application/json" \
      --data-binary @- \
  | jq
```

Each document is split into chunks (350-token target with 50-token overlap), embedded, and saved in the `knowledge_chunks` Qdrant collection. Search for the most similar chunks:

```bash
curl -sG http://localhost:8080/api/knowledge/search \
  --data-urlencode "query=How can I tell if my Spring Boot service is healthy?" \
  | jq
```

## Ask questions with retrieved context

The RAG endpoint retrieves up to three relevant chunks and asks the chat model to answer using only that context. Results below the configured similarity threshold are excluded; when no relevant chunks are found, the endpoint returns a fallback answer with `grounded: false` and no citations.

Ask a question supported by an ingested document:

```bash
jq -n \
  --arg question "How can I check whether my Spring Boot application is healthy?" \
  '{question: $question}' \
  | curl -s -X POST http://localhost:8080/api/rag/ask \
      -H "Content-Type: application/json" \
      --data-binary @- \
  | jq
```

The response includes the answer, whether relevant context was retrieved, and citations identifying the source document, chunk, and similarity score:

```json
{
  "question": "How can I check whether my Spring Boot application is healthy?",
  "answer": "By using the health endpoint provided by Spring Boot Actuator.",
  "grounded": true,
  "citations": [
    {
      "source": "actuator.md",
      "chunkNumber": 1,
      "similarityScore": 0.77
    }
  ]
}
```

Try a question that is not covered by the indexed documents to see the no-context response:

```bash
jq -n \
  --arg question "What is the capital of Japan?" \
  '{question: $question}' \
  | curl -s -X POST http://localhost:8080/api/rag/ask \
      -H "Content-Type: application/json" \
      --data-binary @- \
  | jq
```

Check the collection's stored point count:

```bash
curl -s http://localhost:6333/collections/knowledge_chunks \
  | jq '.result.points_count'
```

## API endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/api/knowledge/documents` | Split, embed, and store a document. JSON body: `{"source":"notes.md","text":"Text to index."}` |
| `GET` | `/api/knowledge/search?query=...` | Return the top three similar stored chunks. |
| `POST` | `/api/rag/ask` | Answer a question from retrieved knowledge-base context and return citations. JSON body: `{"question":"..."}` |
| `GET` | `/api/ask?question=...` | Ask the configured Ollama chat model a question. |
| `POST` | `/api/chunks/preview` | Preview text chunks without storing them. JSON body: `{"text":"Text to split."}` |
| `POST` | `/api/embeddings/compare` | Compare a query embedding with candidate strings. JSON body: `{"query":"...","candidates":["...","..."]}` |

## Configuration

Default model names, Qdrant connection, collection name, and vector dimensions are set in `src/main/resources/application.properties`. The default chat model is `qwen3:4b`, the embedding model is `nomic-embed-text`, and Qdrant stores vectors in the `knowledge_chunks` collection.
