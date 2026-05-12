package com.docuai.service.impl;

import com.docuai.dto.response.DocumentResponse;
import com.docuai.entity.UploadedDocument;
import com.docuai.exception.AppException;
import com.docuai.repository.DocumentRepository;
import com.docuai.service.DocumentService;
import com.docuai.service.EmbeddingService;
import com.docuai.service.StorageService;
import com.docuai.service.TranscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;
    private final StorageService storageService;
    private final EmbeddingService embeddingService;
    private final TranscriptionService transcriptionService;

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "application/pdf",
            "audio/mpeg", "audio/mp3", "audio/wav", "audio/ogg", "audio/m4a",
            "video/mp4", "video/mpeg", "video/webm", "video/quicktime", "video/x-msvideo"
    );

    private static final long MAX_FILE_SIZE = 500L * 1024 * 1024; // 500MB

    @Override
    public UploadedDocument uploadDocument(MultipartFile file, String userId) {
        validateFile(file);

        String storagePath = storageService.store(file, userId);
        String storageUrl = storageService.getUrl(storagePath);

        UploadedDocument doc = UploadedDocument.builder()
                .userId(userId)
                .filename(generateUniqueFilename(file.getOriginalFilename()))
                .originalFilename(file.getOriginalFilename())
                .contentType(file.getContentType())
                .fileSize(file.getSize())
                .storagePath(storagePath)
                .storageUrl(storageUrl)
                .type(detectDocumentType(file.getContentType()))
                .status(UploadedDocument.ProcessingStatus.PENDING)
                .build();

        UploadedDocument saved = documentRepository.save(doc);
        log.info("Document uploaded: {} for user: {}", saved.getId(), userId);

        processDocumentAsync(saved.getId(), storagePath, file);
        return saved;
    }

    @Async
    public void processDocumentAsync(String docId, String storagePath, MultipartFile file) {
        UploadedDocument doc = documentRepository.findById(docId).orElseThrow();

        try {
            doc.setStatus(UploadedDocument.ProcessingStatus.PROCESSING);
            documentRepository.save(doc);

            if (doc.getType() == UploadedDocument.DocumentType.PDF) {
                processPdf(doc, file);
            } else if (doc.getType() == UploadedDocument.DocumentType.AUDIO ||
                       doc.getType() == UploadedDocument.DocumentType.VIDEO) {
                processMediaFile(doc, storagePath);
            }

            doc.setStatus(UploadedDocument.ProcessingStatus.COMPLETED);
            documentRepository.save(doc);
            log.info("Document processed successfully: {}", docId);

        } catch (Exception e) {
            log.error("Error processing document {}: {}", docId, e.getMessage(), e);
            doc.setStatus(UploadedDocument.ProcessingStatus.FAILED);
            doc.setErrorMessage(e.getMessage());
            documentRepository.save(doc);
        }
    }

    private void processPdf(UploadedDocument doc, MultipartFile file) throws IOException {
       try (PDDocument pdfDoc = Loader.loadPDF(file.getBytes())) { 
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(pdfDoc);

            doc.setExtractedText(text);
            doc.setPageCount(pdfDoc.getNumberOfPages());

            // Generate embeddings
            List<String> chunkIds = embeddingService.embedDocument(doc.getId(), doc.getUserId(), text, "text");
            doc.setChunkIds(chunkIds);
            doc.setEmbeddingCount(chunkIds.size());

            // Generate summary and metadata
            String summary = embeddingService.generateSummary(text);
            List<String> topics = embeddingService.extractTopics(text);
            doc.setSummary(summary);
            doc.setTopics(topics);
        }
    }

    private void processMediaFile(UploadedDocument doc, String storagePath) {
        try {
            TranscriptionService.TranscriptionResult result =
                    transcriptionService.transcribe(storagePath, doc.getType());

            doc.setTranscript(result.getText());
            doc.setSegments(result.getSegments());
            doc.setDuration(result.getDuration());
            doc.setLanguage(result.getLanguage());

            // Embed transcript with timestamps
            List<String> chunkIds = embeddingService.embedMediaTranscript(
                    doc.getId(), doc.getUserId(), result.getSegments());
            doc.setChunkIds(chunkIds);
            doc.setEmbeddingCount(chunkIds.size());

            // Summary
            String summary = embeddingService.generateSummary(result.getText());
            doc.setSummary(summary);
            doc.setTopics(embeddingService.extractTopics(result.getText()));

        } catch (Exception e) {
            log.warn("Transcription failed for {}, falling back to file processing: {}", doc.getId(), e.getMessage());
            throw new RuntimeException("Media processing failed: " + e.getMessage(), e);
        }
    }

    @Override
    public Page<DocumentResponse> getUserDocuments(String userId, int page, int size) {
        return documentRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size))
                .map(this::toResponse);
    }

    @Override
    public DocumentResponse getDocument(String docId, String userId) {
        return documentRepository.findByIdAndUserId(docId, userId)
                .map(this::toResponse)
                .orElseThrow(() -> new AppException("Document not found", HttpStatus.NOT_FOUND));
    }

    @Override
    public void deleteDocument(String docId, String userId) {
        UploadedDocument doc = documentRepository.findByIdAndUserId(docId, userId)
                .orElseThrow(() -> new AppException("Document not found", HttpStatus.NOT_FOUND));

        storageService.delete(doc.getStoragePath());
        embeddingService.deleteDocumentEmbeddings(docId);
        documentRepository.delete(doc);
        log.info("Document deleted: {} by user: {}", docId, userId);
    }

    @Override
    public String generateSummary(String docId, String userId) {
        UploadedDocument doc = documentRepository.findByIdAndUserId(docId, userId)
                .orElseThrow(() -> new AppException("Document not found", HttpStatus.NOT_FOUND));

        if (doc.getSummary() != null) {
            return doc.getSummary();
        }

        String textToSummarize = doc.getType() == UploadedDocument.DocumentType.PDF
                ? doc.getExtractedText()
                : doc.getTranscript();

        String summary = embeddingService.generateSummary(textToSummarize);
        doc.setSummary(summary);
        documentRepository.save(doc);
        return summary;
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new AppException("File is empty", HttpStatus.BAD_REQUEST);
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new AppException("File too large. Max 500MB", HttpStatus.BAD_REQUEST);
        }
        if (!ALLOWED_TYPES.contains(file.getContentType())) {
            throw new AppException(
                    "Unsupported file type. Allowed: PDF, MP3, MP4, WAV, OGG, M4A, WEBM, MOV",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private UploadedDocument.DocumentType detectDocumentType(String contentType) {
        if (contentType == null) return UploadedDocument.DocumentType.TEXT;
        if (contentType.contains("pdf")) return UploadedDocument.DocumentType.PDF;
        if (contentType.startsWith("audio/")) return UploadedDocument.DocumentType.AUDIO;
        if (contentType.startsWith("video/")) return UploadedDocument.DocumentType.VIDEO;
        return UploadedDocument.DocumentType.TEXT;
    }

    private String generateUniqueFilename(String originalFilename) {
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        return UUID.randomUUID() + extension;
    }

    public DocumentResponse toResponse(UploadedDocument doc) {
        return DocumentResponse.builder()
                .id(doc.getId())
                .filename(doc.getFilename())
                .originalFilename(doc.getOriginalFilename())
                .contentType(doc.getContentType())
                .fileSize(doc.getFileSize())
                .storageUrl(doc.getStorageUrl())
                .type(doc.getType())
                .status(doc.getStatus())
                .summary(doc.getSummary())
                .topics(doc.getTopics())
                .keyPoints(doc.getKeyPoints())
                .pageCount(doc.getPageCount())
                .duration(doc.getDuration())
                .language(doc.getLanguage())
                .embeddingCount(doc.getEmbeddingCount())
                .errorMessage(doc.getErrorMessage())
                .createdAt(doc.getCreatedAt())
                .updatedAt(doc.getUpdatedAt())
                .build();
    }
}
