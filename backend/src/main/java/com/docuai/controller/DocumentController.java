package com.docuai.controller;

import com.docuai.dto.response.ApiResponse;
import com.docuai.dto.response.DocumentResponse;
import com.docuai.entity.UploadedDocument;
import com.docuai.service.DocumentService;
import com.docuai.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
@Tag(name = "Documents", description = "Document upload and management")
@SecurityRequirement(name = "bearerAuth")
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping("/upload")
    @Operation(summary = "Upload a document (PDF, audio, video)")
    public ResponseEntity<ApiResponse<DocumentResponse>> uploadDocument(
            @RequestParam("file") MultipartFile file) {
        String userId = SecurityUtils.getCurrentUserId();
        UploadedDocument doc = documentService.uploadDocument(file, userId);

        DocumentResponse response = DocumentResponse.builder()
                .id(doc.getId())
                .filename(doc.getFilename())
                .originalFilename(doc.getOriginalFilename())
                .contentType(doc.getContentType())
                .fileSize(doc.getFileSize())
                .type(doc.getType())
                .status(doc.getStatus())
                .storageUrl(doc.getStorageUrl())
                .build();

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Document uploaded successfully. Processing started.", response));
    }

    @GetMapping
    @Operation(summary = "Get all documents for current user")
    public ResponseEntity<ApiResponse<Page<DocumentResponse>>> getDocuments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(ApiResponse.success(documentService.getUserDocuments(userId, page, size)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get document by ID")
    public ResponseEntity<ApiResponse<DocumentResponse>> getDocument(@PathVariable String id) {
        String userId = SecurityUtils.getCurrentUserId();
        return ResponseEntity.ok(ApiResponse.success(documentService.getDocument(id, userId)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a document")
    public ResponseEntity<ApiResponse<Void>> deleteDocument(@PathVariable String id) {
        String userId = SecurityUtils.getCurrentUserId();
        documentService.deleteDocument(id, userId);
        return ResponseEntity.ok(ApiResponse.success("Document deleted", null));
    }

    @PostMapping("/{id}/summarize")
    @Operation(summary = "Generate or retrieve summary")
    public ResponseEntity<ApiResponse<Map<String, String>>> summarize(@PathVariable String id) {
        String userId = SecurityUtils.getCurrentUserId();
        String summary = documentService.generateSummary(id, userId);
        return ResponseEntity.ok(ApiResponse.success(Map.of("summary", summary)));
    }
}
