package com.docuai.controller;

import com.docuai.dto.request.ChatRequest;
import com.docuai.dto.response.ApiResponse;
import com.docuai.entity.Conversation;
import com.docuai.service.ChatService;
import com.docuai.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/chat")
@RequiredArgsConstructor
@Tag(name = "Chat", description = "AI chat with RAG pipeline")
@SecurityRequirement(name = "bearerAuth")
public class ChatController {

    private final ChatService chatService;

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Stream AI response via SSE")
    public Flux<ServerSentEvent<String>> streamChat(@Valid @RequestBody ChatRequest request) {
        String userId = SecurityUtils.getCurrentUserId();

        return chatService.streamChat(request, userId)
                .map(chunk -> ServerSentEvent.<String>builder()
                        .data(chunk)
                        .build())
                .concatWith(Flux.just(ServerSentEvent.<String>builder()
                        .event("done")
                        .data("[DONE]")
                        .build()))
                .timeout(Duration.ofMinutes(5));
    }

    @PostMapping
    @Operation(summary = "Non-streaming chat")
    public ResponseEntity<ApiResponse<Map<String, Object>>> chat(
            @Valid @RequestBody ChatRequest request) {
        String userId = SecurityUtils.getCurrentUserId();
        Map<String, Object> result = chatService.chat(request, userId);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/conversations")
    @Operation(summary = "Get conversation history")
    public ResponseEntity<ApiResponse<Page<Conversation>>> getConversations(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(ApiResponse.success(
                chatService.getUserConversations(userId, page, size)));
    }

    @GetMapping("/conversations/{id}")
    @Operation(summary = "Get a specific conversation")
    public ResponseEntity<ApiResponse<Conversation>> getConversation(@PathVariable String id) {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(ApiResponse.success(chatService.getConversation(id, userId)));
    }

    @DeleteMapping("/conversations/{id}")
    @Operation(summary = "Delete a conversation")
    public ResponseEntity<ApiResponse<Void>> deleteConversation(@PathVariable String id) {
        String userId = SecurityUtils.getCurrentUserId();
        chatService.deleteConversation(id, userId);
        return ResponseEntity.ok(ApiResponse.success("Conversation deleted", null));
    }
}
