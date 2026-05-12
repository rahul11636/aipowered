package com.docuai.entity;

import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "conversations")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Conversation {

    @Id
    private String id;

    @Indexed
    private String userId;

    private String title;

    @Builder.Default
    private List<String> documentIds = new ArrayList<>();

    @Builder.Default
    private List<Message> messages = new ArrayList<>();

    @Builder.Default
    private boolean archived = false;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Message {
        private String id;
        private MessageRole role;
        private String content;
        private List<Source> sources;
        private List<TimestampReference> timestamps;
        private long tokenCount;
        private LocalDateTime createdAt;
    }

    public enum MessageRole {
        USER, ASSISTANT, SYSTEM
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Source {
        private String documentId;
        private String documentName;
        private String chunkId;
        private String content;
        private double relevanceScore;
        private Integer pageNumber;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TimestampReference {
        private String documentId;
        private String documentName;
        private double startTime;
        private double endTime;
        private String text;
    }
}
