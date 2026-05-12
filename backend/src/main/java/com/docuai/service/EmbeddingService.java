package com.docuai.service;

import com.docuai.entity.Conversation;
import com.docuai.entity.UploadedDocument;
import com.docuai.entity.VectorChunk;
import reactor.core.publisher.Flux;

import java.util.List;

public interface EmbeddingService {
    List<String> embedDocument(String docId, String userId, String text, String type);
    List<String> embedMediaTranscript(String docId, String userId, List<UploadedDocument.TranscriptSegment> segments);
    List<VectorChunk> semanticSearch(String query, List<String> documentIds, int topK);
    Flux<String> streamChat(String query, List<VectorChunk> contextChunks, List<Conversation.Message> history);
    String chat(String query, List<VectorChunk> contextChunks, List<Conversation.Message> history);
    String generateSummary(String text);
    List<String> extractTopics(String text);
    void deleteDocumentEmbeddings(String docId);
}
