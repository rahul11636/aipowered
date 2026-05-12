package com.docuai.repository;

import com.docuai.entity.VectorChunk;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VectorChunkRepository extends MongoRepository<VectorChunk, String> {
    List<VectorChunk> findByDocumentIdOrderByChunkIndex(String documentId);
    List<VectorChunk> findByDocumentId(String documentId);
    void deleteByDocumentId(String documentId);
    long countByDocumentId(String documentId);
}
