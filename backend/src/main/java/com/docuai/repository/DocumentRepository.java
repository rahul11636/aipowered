package com.docuai.repository;

import com.docuai.entity.UploadedDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentRepository extends MongoRepository<UploadedDocument, String> {
    Page<UploadedDocument> findByUserIdOrderByCreatedAtDesc(String userId, Pageable pageable);
    List<UploadedDocument> findByUserIdAndType(String userId, UploadedDocument.DocumentType type);
    Optional<UploadedDocument> findByIdAndUserId(String id, String userId);
    long countByUserId(String userId);
    long countByUserIdAndStatus(String userId, UploadedDocument.ProcessingStatus status);
}
