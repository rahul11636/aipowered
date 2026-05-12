package com.docuai.service;

import com.docuai.entity.UploadedDocument;
import lombok.Builder;
import lombok.Data;

import java.util.List;

public interface TranscriptionService {
    TranscriptionResult transcribe(String filePath, UploadedDocument.DocumentType type);

    @Data
    @Builder
    class TranscriptionResult {
        private String text;
        private String language;
        private double duration;
        private List<UploadedDocument.TranscriptSegment> segments;
    }
}
