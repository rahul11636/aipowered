package com.docuai.service;

import com.docuai.dto.response.DocumentResponse;
import com.docuai.entity.UploadedDocument;
import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;

public interface DocumentService {
    UploadedDocument uploadDocument(MultipartFile file, String userId);
    Page<DocumentResponse> getUserDocuments(String userId, int page, int size);
    DocumentResponse getDocument(String docId, String userId);
    void deleteDocument(String docId, String userId);
    String generateSummary(String docId, String userId);
}
