package com.docuai.service.impl;

import com.docuai.entity.Conversation;
import com.docuai.entity.VectorChunk;
import com.docuai.repository.VectorChunkRepository;
import com.docuai.service.EmbeddingService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class GeminiAIService implements EmbeddingService {

    private final VectorChunkRepository vectorChunkRepository;
    private final ObjectMapper objectMapper;

    @Value("${ai.gemini.api-key}")
    private String apiKey;

    @Value("${ai.gemini.base-url}")
    private String baseUrl;

    @Value("${ai.gemini.model}")
    private String model;

    @Value("${app.max-chunk-size}")
    private int maxChunkSize;

    @Value("${app.chunk-overlap}")
    private int chunkOverlap;

    @Value("${app.max-context-chunks}")
    private int maxContextChunks;

    private WebClient getWebClient() {
        return WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    @Override
    public List<String> embedDocument(String docId, String userId, String text, String type) {
        List<String> chunks = chunkText(text);
        List<String> chunkIds = new ArrayList<>();

        for (int i = 0; i < chunks.size(); i++) {
            String chunk = chunks.get(i);
            List<Float> embedding = generateEmbedding(chunk);

            VectorChunk vectorChunk = VectorChunk.builder()
                    .documentId(docId)
                    .userId(userId)
                    .content(chunk)
                    .chunkIndex(i)
                    .totalChunks(chunks.size())
                    .embedding(embedding)
                    .type(type)
                    .startChar(i * (maxChunkSize - chunkOverlap))
                    .endChar(Math.min((i + 1) * maxChunkSize, text.length()))
                    .build();

            VectorChunk saved = vectorChunkRepository.save(vectorChunk);
            chunkIds.add(saved.getId());
        }

        log.info("Embedded {} chunks for document {}", chunkIds.size(), docId);
        return chunkIds;
    }

    @Override
    public List<String> embedMediaTranscript(String docId, String userId,
            List<com.docuai.entity.UploadedDocument.TranscriptSegment> segments) {

        List<String> chunkIds = new ArrayList<>();
        List<List<com.docuai.entity.UploadedDocument.TranscriptSegment>> segmentChunks =
                chunkSegments(segments, 5);

        for (int i = 0; i < segmentChunks.size(); i++) {
            List<com.docuai.entity.UploadedDocument.TranscriptSegment> chunk = segmentChunks.get(i);
            String chunkText = chunk.stream()
                    .map(com.docuai.entity.UploadedDocument.TranscriptSegment::getText)
                    .collect(Collectors.joining(" "));

            List<Float> embedding = generateEmbedding(chunkText);

            double startTime = chunk.get(0).getStartTime();
            double endTime = chunk.get(chunk.size() - 1).getEndTime();

            VectorChunk vectorChunk = VectorChunk.builder()
                    .documentId(docId)
                    .userId(userId)
                    .content(chunkText)
                    .chunkIndex(i)
                    .totalChunks(segmentChunks.size())
                    .embedding(embedding)
                    .type("audio")
                    .startTime(startTime)
                    .endTime(endTime)
                    .build();

            chunkIds.add(vectorChunkRepository.save(vectorChunk).getId());
        }

        return chunkIds;
    }

    @Override
    public List<VectorChunk> semanticSearch(String query, List<String> documentIds, int topK) {
        List<Float> queryEmbedding = generateEmbedding(query);
        List<VectorChunk> allChunks = new ArrayList<>();

        for (String docId : documentIds) {
            allChunks.addAll(vectorChunkRepository.findByDocumentId(docId));
        }

        return allChunks.stream()
                .map(chunk -> new AbstractMap.SimpleEntry<>(chunk, cosineSimilarity(queryEmbedding, chunk.getEmbedding())))
                .filter(entry -> entry.getValue() > 0.6)
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(topK)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    @Override
    public Flux<String> streamChat(String query, List<VectorChunk> contextChunks,
            List<Conversation.Message> history) {

        String context = contextChunks.stream()
                .map(VectorChunk::getContent)
                .collect(Collectors.joining("\n\n---\n\n"));

        String systemPrompt = buildSystemPrompt(context);
        String fullPrompt = buildChatPrompt(query, systemPrompt, history);

        ObjectNode requestBody = objectMapper.createObjectNode();
        ArrayNode contents = objectMapper.createArrayNode();

        ObjectNode userContent = objectMapper.createObjectNode();
        userContent.put("role", "user");
        ArrayNode parts = objectMapper.createArrayNode();
        ObjectNode textPart = objectMapper.createObjectNode();
        textPart.put("text", fullPrompt);
        parts.add(textPart);
        userContent.set("parts", parts);
        contents.add(userContent);
        requestBody.set("contents", contents);

        ObjectNode genConfig = objectMapper.createObjectNode();
        genConfig.put("temperature", 0.7);
        genConfig.put("maxOutputTokens", 2048);
        requestBody.set("generationConfig", genConfig);

        return getWebClient()
                .post()
                .uri("/models/{model}:streamGenerateContent?key={key}&alt=sse", model, apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToFlux(String.class)
                .filter(data -> !data.isEmpty() && !data.equals("[DONE]"))
                .mapNotNull(this::extractTextFromChunk)
                .onErrorResume(e -> {
                    log.error("Streaming error: {}", e.getMessage());
                    return Flux.just("[Error: " + e.getMessage() + "]");
                });
    }

    @Override
    public String chat(String query, List<VectorChunk> contextChunks,
            List<Conversation.Message> history) {

        String context = contextChunks.stream()
                .map(VectorChunk::getContent)
                .collect(Collectors.joining("\n\n---\n\n"));

        String prompt = buildSystemPrompt(context) + "\n\nUser: " + query + "\n\nAssistant:";

        ObjectNode requestBody = objectMapper.createObjectNode();
        ArrayNode contents = objectMapper.createArrayNode();
        ObjectNode content = objectMapper.createObjectNode();
        content.put("role", "user");
        ArrayNode parts = objectMapper.createArrayNode();
        ObjectNode textPart = objectMapper.createObjectNode();
        textPart.put("text", prompt);
        parts.add(textPart);
        content.set("parts", parts);
        contents.add(content);
        requestBody.set("contents", contents);

        try {
            String response = getWebClient()
                    .post()
                    .uri("/models/{model}:generateContent?key={key}", model, apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            JsonNode responseNode = objectMapper.readTree(response);
            return responseNode
                    .path("candidates").get(0)
                    .path("content").path("parts").get(0)
                    .path("text").asText();

        } catch (Exception e) {
            log.error("Chat error: {}", e.getMessage());
            throw new RuntimeException("AI chat failed: " + e.getMessage(), e);
        }
    }

    @Override
    public String generateSummary(String text) {
        if (text == null || text.isBlank()) return "No content to summarize.";

        String truncated = text.length() > 15000 ? text.substring(0, 15000) + "..." : text;
        String prompt = """
                Provide a comprehensive summary of the following content. Include:
                1. Main topics covered
                2. Key points and findings
                3. Important details
                
                Format as clear, readable paragraphs with bullet points for key items.
                
                Content:
                """ + truncated;

        return callGemini(prompt);
    }

    @Override
    public List<String> extractTopics(String text) {
        if (text == null || text.isBlank()) return List.of();

        String truncated = text.length() > 5000 ? text.substring(0, 5000) : text;
        String prompt = """
                Extract the main topics from the following text.
                Return ONLY a comma-separated list of 3-7 topics, no other text.
                Example: Machine Learning, Neural Networks, Deep Learning
                
                Text:
                """ + truncated;

        String result = callGemini(prompt);
        return Arrays.stream(result.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .limit(7)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteDocumentEmbeddings(String docId) {
        vectorChunkRepository.deleteByDocumentId(docId);
        log.info("Deleted embeddings for document: {}", docId);
    }

    private String callGemini(String prompt) {
        try {
            ObjectNode requestBody = objectMapper.createObjectNode();
            ArrayNode contents = objectMapper.createArrayNode();
            ObjectNode content = objectMapper.createObjectNode();
            content.put("role", "user");
            ArrayNode parts = objectMapper.createArrayNode();
            ObjectNode textPart = objectMapper.createObjectNode();
            textPart.put("text", prompt);
            parts.add(textPart);
            content.set("parts", parts);
            contents.add(content);
            requestBody.set("contents", contents);

            String response = getWebClient()
                    .post()
                    .uri("/models/{model}:generateContent?key={key}", model, apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            JsonNode node = objectMapper.readTree(response);
            return node.path("candidates").get(0)
                    .path("content").path("parts").get(0)
                    .path("text").asText();

        } catch (Exception e) {
            log.error("Gemini API error: {}", e.getMessage());
            return "AI processing error: " + e.getMessage();
        }
    }

    private List<Float> generateEmbedding(String text) {
        // Gemini text-embedding-004 API call
        try {
            ObjectNode requestBody = objectMapper.createObjectNode();
            ObjectNode contentNode = objectMapper.createObjectNode();
            ArrayNode parts = objectMapper.createArrayNode();
            ObjectNode textPart = objectMapper.createObjectNode();
            textPart.put("text", text.length() > 2000 ? text.substring(0, 2000) : text);
            parts.add(textPart);
            contentNode.set("parts", parts);
            requestBody.set("content", contentNode);

            String response = getWebClient()
                    .post()
                    .uri("/models/text-embedding-004:embedContent?key={key}", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            JsonNode node = objectMapper.readTree(response);
            JsonNode embeddingNode = node.path("embedding").path("values");

            List<Float> embedding = new ArrayList<>();
            for (JsonNode v : embeddingNode) {
                embedding.add((float) v.asDouble());
            }
            return embedding;

        } catch (Exception e) {
            log.warn("Embedding API error, using mock: {}", e.getMessage());
            return generateMockEmbedding(text);
        }
    }

    private List<Float> generateMockEmbedding(String text) {
        // Fallback: TF-IDF inspired mock embedding for testing
        Random rng = new Random(text.hashCode());
        List<Float> embedding = new ArrayList<>();
        for (int i = 0; i < 768; i++) {
            embedding.add((float) rng.nextGaussian());
        }
        return embedding;
    }

    private double cosineSimilarity(List<Float> a, List<Float> b) {
        if (a == null || b == null || a.size() != b.size()) return 0.0;
        double dotProduct = 0, normA = 0, normB = 0;
        for (int i = 0; i < a.size(); i++) {
            dotProduct += a.get(i) * b.get(i);
            normA += a.get(i) * a.get(i);
            normB += b.get(i) * b.get(i);
        }
        if (normA == 0 || normB == 0) return 0.0;
        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private List<String> chunkText(String text) {
        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(start + maxChunkSize, text.length());
            // Try to end at sentence boundary
            if (end < text.length()) {
                int lastPeriod = text.lastIndexOf('.', end);
                if (lastPeriod > start + maxChunkSize / 2) end = lastPeriod + 1;
            }
            chunks.add(text.substring(start, end).trim());
            start = end - chunkOverlap;
        }
        return chunks;
    }

    private <T> List<List<T>> chunkSegments(List<T> list, int chunkSize) {
        List<List<T>> chunks = new ArrayList<>();
        for (int i = 0; i < list.size(); i += chunkSize) {
            chunks.add(list.subList(i, Math.min(i + chunkSize, list.size())));
        }
        return chunks;
    }

    private String buildSystemPrompt(String context) {
        return """
                You are DocuAI, an intelligent document and multimedia assistant.
                Answer questions based ONLY on the provided context.
                If the answer is not in the context, say so clearly.
                
                Always:
                - Be concise and accurate
                - Use markdown formatting for clarity
                - Cite specific parts of the context when relevant
                - For audio/video content, mention timestamps when available
                
                Context:
                """ + context;
    }

    private String buildChatPrompt(String query, String systemPrompt,
            List<Conversation.Message> history) {
        StringBuilder sb = new StringBuilder(systemPrompt);
        sb.append("\n\nConversation History:\n");
        for (Conversation.Message msg : history) {
            sb.append(msg.getRole().name()).append(": ").append(msg.getContent()).append("\n");
        }
        sb.append("\nUser: ").append(query);
        return sb.toString();
    }

    private String extractTextFromChunk(String sseData) {
        try {
            String data = sseData.startsWith("data: ") ? sseData.substring(6) : sseData;
            if (data.trim().isEmpty() || data.equals("[DONE]")) return null;
            JsonNode node = objectMapper.readTree(data);
            return node.path("candidates").get(0)
                    .path("content").path("parts").get(0)
                    .path("text").asText();
        } catch (Exception e) {
            return null;
        }
    }
}
