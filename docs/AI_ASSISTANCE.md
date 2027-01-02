# Optional AI report assistance

## Design

The report form has two independent authenticated REST operations:

| Endpoint | Purpose |
|---|---|
| GET /api/issues/ai/availability | Returns whether the opt-in feature is enabled (not model health). |
| POST /api/issues/ai/suggest | Generates and validates category, severity and suggested action. |
| POST /api/issues/ai/similar | Ranks up to three possible matches among the 12 most recent reports. |

POST request example:

```json
{"title":"Garbage accumulation near park","description":"Waste near the public park is attracting mosquitoes."}
```

The backend uses Spring AI 1.1.8 and Ollama with Qwen2.5 1.5B for structured suggestions and Nomic Embed Text v1.5 for numerical text embeddings. Cosine similarity is computed in Java for a bounded batch of candidate reports read from PostgreSQL. The 0.72 cutoff is a starting heuristic, not an evaluated probability. Scores are not geographic distance or proof of duplicate incidents. Resolved reports may appear as similar historical reports.

The service is read-only with respect to stored issues. Suggestions never overwrite an issue automatically, and actual submission does not depend on AI. Only the report title and description are sent to the local model; do not include private information in report text. The provider is not given user credentials, images or coordinate fields. Tool execution is disabled.

## Local use (Windows CMD)

After the normal local deployment is working, from the project root:

```cmd
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\start-ai.ps1
```

This uses the same Compose project, database and uploads volumes. The new Ollama model volume is separate. The image and models require several gigabytes of disk space and memory; CPU inference may take time. A cold model load took about 75 seconds on one local test machine; the backend read timeout defaults to 180 seconds and the AI request in the UI allows 190 seconds. These are waiting limits, not speed guarantees. Only one model is kept loaded, so switching between chat and embeddings can cause another cold load. The script downloads both models once, then reuses the local model cache.

Run frontend as before:

```cmd
cd frontend
set "REACT_APP_API_URL=http://localhost:18080"
set "HOST=localhost"
set "PORT=3000"
npm start
```

Log in as citizen, open the report form, type a title and description, and request a suggestion. Apply it only after reviewing it. Try a title and description similar to a previously submitted report and check possible matches.

## Verify model installation and application health

```cmd
docker compose --env-file .env.local -p env-issue-upgrade -f compose.local.yml -f compose.ai.yml exec -T ollama ollama list
curl.exe http://localhost:18080/actuator/health
```

Stop just Ollama to try the unavailable-provider case while leaving the backend and database running:

```cmd
docker compose --env-file .env.local -p env-issue-upgrade -f compose.local.yml -f compose.ai.yml stop ollama
```

Restart the model service when finished:

```cmd
docker compose --env-file .env.local -p env-issue-upgrade -f compose.local.yml -f compose.ai.yml up -d ollama
```

To switch back to normal reporting without AI, stop Ollama as above and run scripts/start-local.ps1. Never run down -v: the existing database and uploads must survive upgrades.

## Testing and limits

The backend is compiled for Java 17. The regular CI suite does not pull or run a model; tests mock the model interfaces and use a simulated local Ollama HTTP API to verify the real Spring AI client integration. The UI and model quality require a separate local smoke test.

AI is disabled by default (including hosted deployment). No external API key is needed for the optional local feature. The app must not expose Ollama to the public internet. A CPU-only small model can misclassify a report, return an invalid response or take longer than the client timeout; validation and a friendly 503 error let reporting continue. Concurrent model requests are limited to one per backend instance.

The current semantic search is deliberately bounded and computed on demand. It is not an indexed vector database, full historical search, RAG, or a geographic duplicate detector. A larger deployment would need persistent versioned vectors, a location filter, and a similarity threshold evaluated using labeled test data. If enabled publicly, additional rate limits, monitoring, privacy review and deployment capacity are required.

## References

- https://docs.spring.io/spring-ai/reference/1.1/api/chat/ollama-chat.html
- https://docs.spring.io/spring-ai/reference/1.1/api/embeddings/ollama-embeddings.html
- https://spring.io/blog/2026/06/12/spring-ai-1-1-8-1-0-9-avaialble-now/
- https://ollama.com/library/qwen2.5:1.5b
- https://ollama.com/library/nomic-embed-text
