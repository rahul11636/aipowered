package com.docuai.service;

import com.docuai.dto.response.DocumentResponse;
import com.docuai.entity.UploadedDocument;
import com.docuai.exception.AppException;
import com.docuai.repository.DocumentRepository;
import com.docuai.service.impl.DocumentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock private DocumentRepository documentRepository;
    @Mock private StorageService storageService;
    @Mock private EmbeddingService embeddingService;
    @Mock private TranscriptionService transcriptionService;

    @InjectMocks private DocumentServiceImpl documentService;

    private UploadedDocument testDoc;

    @BeforeEach
    void setUp() {
        testDoc = UploadedDocument.builder()
                .id("doc123")
                .userId("user123")
                .originalFilename("test.pdf")
                .filename("uuid-test.pdf")
                .contentType("application/pdf")
                .fileSize(1024L)
                .storagePath("user123/uuid-test.pdf")
                .storageUrl("/api/v1/files/user123/uuid-test.pdf")
                .type(UploadedDocument.DocumentType.PDF)
                .status(UploadedDocument.ProcessingStatus.COMPLETED)
                .build();
    }

    @Test
    void uploadDocument_ShouldReturnPending_WhenValidPDF() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.pdf", "application/pdf", new byte[1024]);

        when(storageService.store(any(), eq("user123"))).thenReturn("user123/uuid.pdf");
        when(storageService.getUrl(any())).thenReturn("/api/v1/files/user123/uuid.pdf");
        when(documentRepository.save(any())).thenReturn(testDoc);

        UploadedDocument result = documentService.uploadDocument(file, "user123");

        assertThat(result).isNotNull();
        verify(documentRepository).save(any(UploadedDocument.class));
        verify(storageService).store(any(MultipartFile.class), eq("user123"));
    }

    @Test
    void uploadDocument_ShouldThrow_WhenFileTypeInvalid() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.exe", "application/x-msdownload", new byte[100]);

        assertThatThrownBy(() -> documentService.uploadDocument(file, "user123"))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("Unsupported file type");
    }

    @Test
    void uploadDocument_ShouldThrow_WhenFileEmpty() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "empty.pdf", "application/pdf", new byte[0]);

        assertThatThrownBy(() -> documentService.uploadDocument(file, "user123"))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("empty");
    }

    @Test
    void getDocument_ShouldReturnDocument_WhenExists() {
        when(documentRepository.findByIdAndUserId("doc123", "user123"))
                .thenReturn(Optional.of(testDoc));

        DocumentResponse response = documentService.getDocument("doc123", "user123");

        assertThat(response.getId()).isEqualTo("doc123");
        assertThat(response.getOriginalFilename()).isEqualTo("test.pdf");
    }

    @Test
    void getDocument_ShouldThrow_WhenNotFound() {
        when(documentRepository.findByIdAndUserId(any(), any()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> documentService.getDocument("notexist", "user123"))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void deleteDocument_ShouldDeleteFileAndEmbeddings() {
        when(documentRepository.findByIdAndUserId("doc123", "user123"))
                .thenReturn(Optional.of(testDoc));

        documentService.deleteDocument("doc123", "user123");

        verify(storageService).delete("user123/uuid-test.pdf");
        verify(embeddingService).deleteDocumentEmbeddings("doc123");
        verify(documentRepository).delete(testDoc);
    }

    @Test
    void getUserDocuments_ShouldReturnPaginatedResults() {
        Page<UploadedDocument> page = new PageImpl<>(List.of(testDoc));
        when(documentRepository.findByUserIdOrderByCreatedAtDesc(eq("user123"), any()))
                .thenReturn(page);

        Page<DocumentResponse> result = documentService.getUserDocuments("user123", 0, 10);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getId()).isEqualTo("doc123");
    }

    @Test
    void generateSummary_ShouldReturnExistingSummary_WhenAlreadyGenerated() {
        testDoc.setSummary("Existing summary");
        when(documentRepository.findByIdAndUserId("doc123", "user123"))
                .thenReturn(Optional.of(testDoc));

        String summary = documentService.generateSummary("doc123", "user123");

        assertThat(summary).isEqualTo("Existing summary");
        verify(embeddingService, never()).generateSummary(any());
    }

    @Test
    void generateSummary_ShouldCallAI_WhenNoExistingSummary() {
        testDoc.setSummary(null);
        testDoc.setExtractedText("Long text content...");
        when(documentRepository.findByIdAndUserId("doc123", "user123"))
                .thenReturn(Optional.of(testDoc));
        when(embeddingService.generateSummary(any())).thenReturn("AI-generated summary");
        when(documentRepository.save(any())).thenReturn(testDoc);

        String summary = documentService.generateSummary("doc123", "user123");

        assertThat(summary).isEqualTo("AI-generated summary");
        verify(embeddingService).generateSummary("Long text content...");
    }
}
