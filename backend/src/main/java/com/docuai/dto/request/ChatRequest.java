package com.docuai.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class ChatRequest {

    @NotBlank(message = "Message is required")
    @Size(max = 4000, message = "Message too long")
    private String message;

    private String conversationId;

    private List<String> documentIds;

    private boolean stream = true;

    private ChatSettings settings;

    @Data
    public static class ChatSettings {
        private Float temperature = 0.7f;
        private Integer maxTokens = 2048;
        private boolean includeTimestamps = true;
        private boolean includeSources = true;
    }
}
