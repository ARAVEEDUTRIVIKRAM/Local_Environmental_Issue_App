package com.environment.service;

import com.environment.dto.IssueAiRequest;
import com.environment.model.*;
import com.environment.repository.IssueRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class IssueAiServiceTest {
    @SuppressWarnings("unchecked")
    private final ObjectProvider<ChatModel> chat = mock(ObjectProvider.class);
    @SuppressWarnings("unchecked")
    private final ObjectProvider<EmbeddingModel> embeddings = mock(ObjectProvider.class);
    private final ChatModel chatModel = mock(ChatModel.class);
    private final EmbeddingModel embeddingModel = mock(EmbeddingModel.class);
    private final IssueRepository issues = mock(IssueRepository.class);
    private IssueAiService service;
    private final IssueAiRequest request = new IssueAiRequest("Garbage", "Waste piled beside park");

    @BeforeEach void prepare() {
        service = new IssueAiService(true, chat, embeddings, issues, new ObjectMapper());
        when(chat.getIfAvailable()).thenReturn(chatModel);
        when(embeddings.getIfAvailable()).thenReturn(embeddingModel);
    }

    @Test void parsesStructuredOutput() {
        when(chatModel.call(any(Prompt.class))).thenReturn(new ChatResponse(List.of(new Generation(
                new AssistantMessage("""
                        {"category":"SANITATION","severity":"HIGH","suggestedAction":"Arrange collection"}
                        """)))));
        var result = service.suggest(request);
        assertEquals(IssueCategory.SANITATION, result.category());
        assertEquals(IssueSeverity.HIGH, result.severity());
        assertEquals("Arrange collection", result.suggestedAction());
    }
    @Test void rejectsUnknownCategory() {
        assertEquals(503, assertThrows(ResponseStatusException.class, () ->
                service.parseSuggestion("{\"category\":\"UNKNOWN\",\"severity\":\"HIGH\",\"suggestedAction\":\"test\"}"))
                .getStatusCode().value());
    }
    @Test void rejectsInvalidAndIncompleteJson() {
        for (String bad : List.of("not json", "[]", "{\"category\":\"SANITATION\"}", "{\"category\":\"SANITATION\",\"severity\":\"LOW\",\"suggestedAction\":42}"))
            assertThrows(ResponseStatusException.class, () -> service.parseSuggestion(bad));
    }
    @Test void unavailableProviderDoesNotLeakDetailsAndPermitReleased() {
        when(chatModel.call(any(Prompt.class))).thenThrow(new IllegalStateException("private backend detail"))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage(
                    "{\"category\":\"OTHER\",\"severity\":\"LOW\",\"suggestedAction\":\"Inspect\"}")))));
        var failure = assertThrows(ResponseStatusException.class, () -> service.suggest(request));
        assertEquals(503, failure.getStatusCode().value());
        assertFalse(failure.getReason().contains("private backend detail"));
        assertEquals(IssueSeverity.LOW, service.suggest(request).severity());
    }
    @Test void disabledSkipsAllModelsAndDatabase() {
        var disabled = new IssueAiService(false, chat, embeddings, issues, new ObjectMapper());
        assertEquals(503, assertThrows(ResponseStatusException.class, () -> disabled.suggest(request)).getStatusCode().value());
        assertThrows(ResponseStatusException.class, () -> disabled.similar(request));
        verifyNoInteractions(chatModel, embeddingModel, issues);
    }
    @Test void findsAndRanksSimilarIssuesUsingEmbeddings() {
        when(issues.findTop12ByOrderByCreatedAtDescIdDesc()).thenReturn(List.of(
                issue(1L, "Moderate match"), issue(2L, "Unrelated"), issue(3L, "Exact match")));
        when(embeddingModel.embed(anyList())).thenReturn(List.of(
                new float[]{1, 0}, new float[]{0.9f, 0.4f}, new float[]{0, 1}, new float[]{1, 0}));
        var result = service.similar(request);
        assertEquals(List.of(3L, 1L), result.stream().map(i -> i.id()).toList());
        assertEquals(1, result.get(0).similarity(), 0.001);
        verify(embeddingModel).embed(argThat((List<String> inputs) ->
                inputs.size() == 4 && inputs.get(0).startsWith("search_query: ")
                        && inputs.get(1).startsWith("search_document: ")));
    }
    @Test void noCandidatesSkipsEmbeddingRequest() {
        when(issues.findTop12ByOrderByCreatedAtDescIdDesc()).thenReturn(List.of());
        assertTrue(service.similar(request).isEmpty());
        verifyNoInteractions(embeddingModel);
    }
    @Test void cosineHandlesInvalidVectors() {
        assertEquals(0, IssueAiService.cosine(new float[]{1, 0}, new float[]{0, 1}), 0.001);
        assertThrows(ResponseStatusException.class, () -> IssueAiService.cosine(new float[]{0}, new float[]{1}));
        assertThrows(ResponseStatusException.class, () -> IssueAiService.cosine(new float[]{1}, new float[]{1, 0}));
        assertThrows(ResponseStatusException.class, () -> IssueAiService.cosine(new float[]{Float.NaN}, new float[]{1}));
    }

    private Issue issue(long id, String title) {
        return Issue.builder().id(id).title(title).description("Sample").status(IssueStatus.OPEN).build();
    }
}
