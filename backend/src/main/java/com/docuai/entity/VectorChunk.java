package com.docuai.entity;

import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Document(collection = "vector_chunks")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VectorChunk {

    @Id
    private String id;

    @Indexed
    private String documentId;

    @Indexed
    private String userId;

    private String content;
    private int chunkIndex;
    private int totalChunks;

    private List<Float> embedding;

    // For text documents
    private Integer pageNumber;
    private Integer startChar;
    private Integer endChar;

    // For audio/video
    private Double startTime;
    private Double endTime;

    private String type; // text, audio, video

    @CreatedDate
    private LocalDateTime createdAt;
}
