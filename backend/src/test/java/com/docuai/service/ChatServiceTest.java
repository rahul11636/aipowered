package com.docuai.service;

import com.docuai.dto.request.ChatRequest;
import com.docuai.entity.Conversation;
import com.docuai.entity.VectorChunk;
import com.docuai.exception.AppException;
import com.docuai.repository.ConversationRepository;
import com.docuai.repository.DocumentRepository;
import com.docuai.service.impl.ChatServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock private ConversationRepository conversationRepository;
    @Mock private DocumentRepository documentRepository;
    @Mock private EmbeddingService embeddingService;

    @InjectMocks private ChatServiceImpl chatService;

    private Conversation testConversation;
    private ChatRequest testRequest;
    private List<VectorChunk> testChunks;

    @BeforeEach
    void setUp() {
        testConversation = Conversation.builder()
                .id("conv123")
                .userId("user123")
                .title("Test Conversation")
                .documentIds(new ArrayList<>(List.of("doc1")))
                .messages(new ArrayList<>())
                .build();

        testRequest = new ChatRequest();
        testRequest.setMessage("What is machine learning?");
        testRequest.setConversationId("conv123");
        testRequest.setDocumentIds(List.of("doc1"));

        VectorChunk chunk = VectorChunk.builder()
                .id("chunk1")
                .documentId("doc1")
                .content("Machine learning is a subset of AI...")
                .chunkIndex(0)
                .build();
        testChunks = List.of(chunk);
    }

    @Test
    void chat_ShouldReturnResponse_WithExistingConversation() {
        when(conversationRepository.findByIdAndUserId("conv123", "user123"))
                .thenReturn(Optional.of(testConversation));
        when(embeddingService.semanticSearch(any(), any(), anyInt()))
                .thenReturn(testChunks);
        when(embeddingService.chat(any(), any(), any()))
                .thenReturn("Machine learning is a method of data analysis...");
        when(conversationRepository.save(any())).thenReturn(testConversation);

        Map<String, Object> result = chatService.chat(testRequest, "user123");

        assertThat(result).containsKey("response");
        assertThat(result.get("response")).isEqualTo("Machine learning is a method of data analysis...");
        assertThat(result).containsKey("conversationId");
        verify(conversationRepository).save(any(Conversation.class));
    }

    @Test
    void chat_ShouldCreateNewConversation_WhenNoConversationId() {
        testRequest.setConversationId(null);
        Conversation newConv = Conversation.builder()
                .id("new-conv")
                .userId("user123")
                .title("New Conversation")
                .documentIds(new ArrayList<>(List.of("doc1")))
                .messages(new ArrayList<>())
                .build();

        when(conversationRepository.save(any())).thenReturn(newConv);
        when(embeddingService.semanticSearch(any(), any(), anyInt())).thenReturn(testChunks);
        when(embeddingService.chat(any(), any(), any())).thenReturn("AI response");

        Map<String, Object> result = chatService.chat(testRequest, "user123");

        assertThat(result.get("conversationId")).isEqualTo("new-conv");
    }

    @Test
    void chat_ShouldSaveBothMessages_UserAndAssistant() {
        when(conversationRepository.findByIdAndUserId(any(), any()))
                .thenReturn(Optional.of(testConversation));
        when(embeddingService.semanticSearch(any(), any(), anyInt())).thenReturn(testChunks);
        when(embeddingService.chat(any(), any(), any())).thenReturn("AI response here");
        when(conversationRepository.save(any())).thenAnswer(inv -> {
            Conversation saved = inv.getArgument(0);
            return saved;
        });

        chatService.chat(testRequest, "user123");

        verify(conversationRepository).save(argThat(conv ->
                conv.getMessages().stream().anyMatch(m -> m.getRole() == Conversation.MessageRole.USER) &&
                conv.getMessages().stream().anyMatch(m -> m.getRole() == Conversation.MessageRole.ASSISTANT)
        ));
    }

    @Test
    void getConversation_ShouldReturnConversation_WhenExists() {
        when(conversationRepository.findByIdAndUserId("conv123", "user123"))
                .thenReturn(Optional.of(testConversation));

        Conversation result = chatService.getConversation("conv123", "user123");

        assertThat(result.getId()).isEqualTo("conv123");
        assertThat(result.getTitle()).isEqualTo("Test Conversation");
    }

    @Test
    void getConversation_ShouldThrowNotFound_WhenMissing() {
        when(conversationRepository.findByIdAndUserId(any(), any()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> chatService.getConversation("bad-id", "user123"))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void deleteConversation_ShouldCallDelete() {
        when(conversationRepository.findByIdAndUserId("conv123", "user123"))
                .thenReturn(Optional.of(testConversation));

        chatService.deleteConversation("conv123", "user123");

        verify(conversationRepository).delete(testConversation);
    }

    @Test
    void getUserConversations_ShouldReturnPaginatedList() {
        Page<Conversation> page = new PageImpl<>(List.of(testConversation));
        when(conversationRepository.findByUserIdAndArchivedFalseOrderByUpdatedAtDesc(
                eq("user123"), any(Pageable.class))).thenReturn(page);

        Page<Conversation> result = chatService.getUserConversations("user123", 0, 20);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getId()).isEqualTo("conv123");
    }
}
