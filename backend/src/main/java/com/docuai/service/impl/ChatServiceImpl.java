package com.docuai.service.impl;

import com.docuai.dto.request.ChatRequest;
import com.docuai.entity.Conversation;
import com.docuai.entity.VectorChunk;
import com.docuai.exception.AppException;
import com.docuai.repository.ConversationRepository;
import com.docuai.repository.DocumentRepository;
import com.docuai.service.ChatService;
import com.docuai.service.EmbeddingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatServiceImpl implements ChatService {

    private final ConversationRepository conversationRepository;
    private final DocumentRepository documentRepository;
    private final EmbeddingService embeddingService;

    @Override
    public Flux<String> streamChat(ChatRequest request, String userId) {
        Conversation conversation = getOrCreateConversation(request, userId);

        List<String> docIds = resolveDocumentIds(request, conversation, userId);

        List<VectorChunk> relevantChunks = embeddingService.semanticSearch(
                request.getMessage(), docIds, 5);

        Conversation.Message userMsg = Conversation.Message.builder()
                .id(UUID.randomUUID().toString())
                .role(Conversation.MessageRole.USER)
                .content(request.getMessage())
                .createdAt(LocalDateTime.now())
                .build();

        conversation.getMessages().add(userMsg);

        List<Conversation.Message> recentHistory = getRecentHistory(conversation, 10);

        StringBuilder fullResponse = new StringBuilder();
        List<Conversation.Source> sources = buildSources(relevantChunks);
        List<Conversation.TimestampReference> timestamps = buildTimestamps(relevantChunks);

        return embeddingService.streamChat(request.getMessage(), relevantChunks, recentHistory)
                .doOnNext(chunk -> fullResponse.append(chunk))
                .doOnComplete(() -> {
                    Conversation.Message assistantMsg = Conversation.Message.builder()
                            .id(UUID.randomUUID().toString())
                            .role(Conversation.MessageRole.ASSISTANT)
                            .content(fullResponse.toString())
                            .sources(sources)
                            .timestamps(timestamps)
                            .createdAt(LocalDateTime.now())
                            .build();
                    conversation.getMessages().add(assistantMsg);
                    updateConversationTitle(conversation);
                    conversationRepository.save(conversation);
                })
                .doOnError(e -> log.error("Chat stream error: {}", e.getMessage()));
    }

    @Override
    public Map<String, Object> chat(ChatRequest request, String userId) {
        Conversation conversation = getOrCreateConversation(request, userId);
        List<String> docIds = resolveDocumentIds(request, conversation, userId);

        List<VectorChunk> relevantChunks = embeddingService.semanticSearch(
                request.getMessage(), docIds, 5);

        List<Conversation.Message> recentHistory = getRecentHistory(conversation, 10);

        String response = embeddingService.chat(request.getMessage(), relevantChunks, recentHistory);

        Conversation.Message userMsg = Conversation.Message.builder()
                .id(UUID.randomUUID().toString())
                .role(Conversation.MessageRole.USER)
                .content(request.getMessage())
                .createdAt(LocalDateTime.now())
                .build();

        List<Conversation.Source> sources = buildSources(relevantChunks);
        List<Conversation.TimestampReference> timestamps = buildTimestamps(relevantChunks);

        Conversation.Message assistantMsg = Conversation.Message.builder()
                .id(UUID.randomUUID().toString())
                .role(Conversation.MessageRole.ASSISTANT)
                .content(response)
                .sources(sources)
                .timestamps(timestamps)
                .createdAt(LocalDateTime.now())
                .build();

        conversation.getMessages().add(userMsg);
        conversation.getMessages().add(assistantMsg);
        updateConversationTitle(conversation);
        conversationRepository.save(conversation);

        Map<String, Object> result = new HashMap<>();
        result.put("response", response);
        result.put("conversationId", conversation.getId());
        result.put("sources", sources);
        result.put("timestamps", timestamps);
        result.put("messageId", assistantMsg.getId());
        return result;
    }

    @Override
    public Page<Conversation> getUserConversations(String userId, int page, int size) {
        return conversationRepository.findByUserIdAndArchivedFalseOrderByUpdatedAtDesc(
                userId, PageRequest.of(page, size));
    }

    @Override
    public Conversation getConversation(String conversationId, String userId) {
        return conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new AppException("Conversation not found", HttpStatus.NOT_FOUND));
    }

    @Override
    public void deleteConversation(String conversationId, String userId) {
        Conversation conv = conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new AppException("Conversation not found", HttpStatus.NOT_FOUND));
        conversationRepository.delete(conv);
    }

    private Conversation getOrCreateConversation(ChatRequest request, String userId) {
        if (request.getConversationId() != null && !request.getConversationId().isBlank()) {
            return conversationRepository.findByIdAndUserId(request.getConversationId(), userId)
                    .orElseGet(() -> createNewConversation(request, userId));
        }
        return createNewConversation(request, userId);
    }

    private Conversation createNewConversation(ChatRequest request, String userId) {
        Conversation conv = Conversation.builder()
                .userId(userId)
                .title("New Conversation")
                .documentIds(request.getDocumentIds() != null ? request.getDocumentIds() : new ArrayList<>())
                .messages(new ArrayList<>())
                .build();
        return conversationRepository.save(conv);
    }

    private List<String> resolveDocumentIds(ChatRequest request, Conversation conversation, String userId) {
        Set<String> docIds = new HashSet<>();
        if (conversation.getDocumentIds() != null) docIds.addAll(conversation.getDocumentIds());
        if (request.getDocumentIds() != null) {
            docIds.addAll(request.getDocumentIds());
            conversation.getDocumentIds().addAll(request.getDocumentIds());
        }
        return new ArrayList<>(docIds);
    }

    private List<Conversation.Message> getRecentHistory(Conversation conversation, int count) {
        List<Conversation.Message> messages = conversation.getMessages();
        int start = Math.max(0, messages.size() - count);
        return messages.subList(start, messages.size());
    }

    private List<Conversation.Source> buildSources(List<VectorChunk> chunks) {
        return chunks.stream()
                .map(chunk -> Conversation.Source.builder()
                        .documentId(chunk.getDocumentId())
                        .chunkId(chunk.getId())
                        .content(chunk.getContent().length() > 200
                                ? chunk.getContent().substring(0, 200) + "..."
                                : chunk.getContent())
                        .pageNumber(chunk.getPageNumber())
                        .relevanceScore(0.85)
                        .build())
                .collect(Collectors.toList());
    }

    private List<Conversation.TimestampReference> buildTimestamps(List<VectorChunk> chunks) {
        return chunks.stream()
                .filter(chunk -> chunk.getStartTime() != null)
                .map(chunk -> Conversation.TimestampReference.builder()
                        .documentId(chunk.getDocumentId())
                        .startTime(chunk.getStartTime())
                        .endTime(chunk.getEndTime())
                        .text(chunk.getContent().length() > 100
                                ? chunk.getContent().substring(0, 100) + "..."
                                : chunk.getContent())
                        .build())
                .collect(Collectors.toList());
    }

    private void updateConversationTitle(Conversation conversation) {
        if ("New Conversation".equals(conversation.getTitle()) &&
                !conversation.getMessages().isEmpty()) {
            String firstMsg = conversation.getMessages().get(0).getContent();
            String title = firstMsg.length() > 50
                    ? firstMsg.substring(0, 50) + "..."
                    : firstMsg;
            conversation.setTitle(title);
        }
    }
}
