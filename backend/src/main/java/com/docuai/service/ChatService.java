package com.docuai.service;

import com.docuai.dto.request.ChatRequest;
import com.docuai.entity.Conversation;
import org.springframework.data.domain.Page;
import reactor.core.publisher.Flux;

import java.util.Map;

public interface ChatService {
    Flux<String> streamChat(ChatRequest request, String userId);
    Map<String, Object> chat(ChatRequest request, String userId);
    Page<Conversation> getUserConversations(String userId, int page, int size);
    Conversation getConversation(String conversationId, String userId);
    void deleteConversation(String conversationId, String userId);
}
