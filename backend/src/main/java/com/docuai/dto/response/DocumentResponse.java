package com.docuai.dto.response;

import com.docuai.entity.UploadedDocument;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class DocumentResponse {
    private String id;
    private String filename;
    private String originalFilename;
    private String contentType;
    private long fileSize;
    private String storageUrl;
    private UploadedDocument.DocumentType type;
    private UploadedDocument.ProcessingStatus status;
    private String summary;
    private List<String> topics;
    private List<String> keyPoints;
    private Integer pageCount;
    private Double duration;
    private String language;
    private Integer embeddingCount;
    private String errorMessage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
