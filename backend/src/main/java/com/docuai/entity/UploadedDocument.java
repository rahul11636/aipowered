package com.docuai.entity;

import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Document(collection = "documents")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UploadedDocument {

    @Id
    private String id;

    @Indexed
    private String userId;

    private String filename;
    private String originalFilename;
    private String contentType;
    private long fileSize;
    private String storagePath;
    private String storageUrl;

    private DocumentType type;
    private ProcessingStatus status;

    // For PDFs
    private String extractedText;
    private Integer pageCount;
    private List<String> chunkIds;

    // For Audio/Video
    private String transcript;
    private List<TranscriptSegment> segments;
    private Double duration;
    private String language;

    // Summary & metadata
    private String summary;
    private List<String> topics;
    private List<String> keyPoints;
    private DocumentMetadata metadata;

    // Vector embedding ref
    private String collectionName;
    private Integer embeddingCount;

    private String errorMessage;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    public enum DocumentType {
        PDF, AUDIO, VIDEO, TEXT
    }

    public enum ProcessingStatus {
        PENDING, PROCESSING, COMPLETED, FAILED
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TranscriptSegment {
        private String id;
        private String text;
        private Double startTime;
        private Double endTime;
        private String speaker;
        private Double confidence;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DocumentMetadata {
        private String author;
        private String title;
        private String description;
        private String creationDate;
        private List<String> tags;
    }
}
