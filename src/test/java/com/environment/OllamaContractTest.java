package com.environment;

import com.environment.dto.IssueAiRequest;
import com.environment.model.*;
import com.environment.repository.IssueRepository;
import com.environment.service.IssueAiService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {"app.demo.enabled=false", "app.ai.enabled=true",
        "spring.ai.model.chat=ollama", "spring.ai.model.embedding=ollama"})
@Transactional
class OllamaContractTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final AtomicReference<JsonNode> CHAT_REQUEST = new AtomicReference<>();
    private static final AtomicReference<JsonNode> EMBED_REQUEST = new AtomicReference<>();
    private static final HttpServer SERVER = startServer();
    @Autowired IssueAiService service;
    @Autowired IssueRepository issues;

    private static HttpServer startServer() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/api/chat", exchange -> {
                try (exchange) {
                    CHAT_REQUEST.set(JSON.readTree(exchange.getRequestBody()));
                    byte[] body = JSON.writeValueAsBytes(Map.of(
                            "model", "qwen2.5:1.5b", "created_at", "2025-01-01T00:00:00Z",
                            "message", Map.of("role", "assistant", "content",
                                    "{\"category\":\"SANITATION\",\"severity\":\"HIGH\",\"suggestedAction\":\"Schedule collection\"}"),
                            "done", true, "done_reason", "stop", "prompt_eval_count", 30, "eval_count", 25));
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, body.length);
                    exchange.getResponseBody().write(body);
                }
            });
            server.createContext("/api/embed", exchange -> {
                try (exchange) {
                    JsonNode request = JSON.readTree(exchange.getRequestBody());
                    EMBED_REQUEST.set(request);
                    var vectors = new java.util.ArrayList<List<Double>>();
                    for (int i = 0; i < request.path("input").size(); i++) vectors.add(List.of(1.0, 0.0));
                    byte[] body = JSON.writeValueAsBytes(Map.of("model", "nomic-embed-text:v1.5",
                            "embeddings", vectors, "prompt_eval_count", 20, "total_duration", 100, "load_duration", 10));
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, body.length);
                    exchange.getResponseBody().write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException ex) { throw new IllegalStateException(ex); }
    }

    @DynamicPropertySource static void ollamaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.ai.ollama.base-url", () -> "http://127.0.0.1:" + SERVER.getAddress().getPort());
    }

    @AfterAll static void stopServer() { SERVER.stop(0); }

    @Test void realSpringAiClientSendsJsonFormatAndMapsResponse() {
        var result = service.suggest(new IssueAiRequest("Garbage", "Waste beside public park"));
        assertEquals(IssueCategory.SANITATION, result.category());
        assertEquals("qwen2.5:1.5b", CHAT_REQUEST.get().path("model").asText());
        assertEquals("json", CHAT_REQUEST.get().path("format").asText());
        assertEquals("system", CHAT_REQUEST.get().path("messages").get(0).path("role").asText());
    }

    @Test void realSpringAiEmbeddingClientSendsBatchAndComputesSimilarity() {
        Issue issue = issues.saveAndFlush(Issue.builder().title("Waste at park").description("Garbage")
                .status(IssueStatus.RESOLVED).category(IssueCategory.SANITATION).severity(IssueSeverity.HIGH)
                .createdAt(Instant.now()).build());
        var result = service.similar(new IssueAiRequest("Garbage", "Waste at park"));
        assertTrue(result.stream().anyMatch(match -> match.id().equals(issue.getId())));
        assertEquals("nomic-embed-text:v1.5", EMBED_REQUEST.get().path("model").asText());
        assertEquals(2, EMBED_REQUEST.get().path("input").size());
    }
}
