package com.docuai.service.impl;

import com.docuai.entity.UploadedDocument;
import com.docuai.service.StorageService;
import com.docuai.service.TranscriptionService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class WhisperTranscriptionService implements TranscriptionService {

    private final StorageService storageService;
    private final ObjectMapper objectMapper;

    @Value("${ai.openai.api-key:}")
    private String openAiApiKey;

    @Value("${storage.local.path:./uploads}")
    private String storagePath;

    @Override
    public TranscriptionResult transcribe(String filePath, UploadedDocument.DocumentType type) {
        try {
            if (openAiApiKey != null && !openAiApiKey.isBlank()) {
                return transcribeWithWhisper(filePath);
            } else {
                log.warn("No OpenAI API key configured, using mock transcription");
                return mockTranscription(filePath, type);
            }
        } catch (Exception e) {
            log.error("Transcription error: {}", e.getMessage(), e);
            return mockTranscription(filePath, type);
        }
    }

    private TranscriptionResult transcribeWithWhisper(String filePath) throws Exception {
        File audioFile = new File(storagePath, filePath);
        if (!audioFile.exists()) {
            throw new RuntimeException("Audio file not found: " + filePath);
        }

        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("file", new FileSystemResource(audioFile));
        builder.part("model", "whisper-1");
        builder.part("response_format", "verbose_json");
        builder.part("timestamp_granularities[]", "segment");

        WebClient whisperClient = WebClient.builder()
                .baseUrl("https://api.openai.com/v1")
                .defaultHeader("Authorization", "Bearer " + openAiApiKey)
                .build();

        String response = whisperClient.post()
                .uri("/audio/transcriptions")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData(builder.build()))
                .retrieve()
                .bodyToMono(String.class)
                .block();

        return parseWhisperResponse(response);
    }

    private TranscriptionResult parseWhisperResponse(String response) throws Exception {
        JsonNode node = objectMapper.readTree(response);
        String text = node.path("text").asText();
        String language = node.path("language").asText("en");
        double duration = node.path("duration").asDouble(0);

        List<UploadedDocument.TranscriptSegment> segments = new ArrayList<>();
        JsonNode segmentsNode = node.path("segments");
        if (segmentsNode.isArray()) {
            for (JsonNode seg : segmentsNode) {
                segments.add(UploadedDocument.TranscriptSegment.builder()
                        .id(UUID.randomUUID().toString())
                        .text(seg.path("text").asText())
                        .startTime(seg.path("start").asDouble())
                        .endTime(seg.path("end").asDouble())
                        .confidence(seg.path("no_speech_prob").asDouble(0.9))
                        .build());
            }
        }

        return TranscriptionResult.builder()
                .text(text)
                .language(language)
                .duration(duration)
                .segments(segments)
                .build();
    }

    private TranscriptionResult mockTranscription(String filePath, UploadedDocument.DocumentType type) {
        String mockText = "This is a mock transcription for " + filePath + ". " +
                "In a production environment, this would use Whisper ASR to generate accurate transcriptions " +
                "with timestamps. The system supports multiple languages and produces segment-level timestamps " +
                "for precise navigation.";

        List<UploadedDocument.TranscriptSegment> segments = new ArrayList<>();
        String[] sentences = mockText.split("\\. ");
        double time = 0;
        for (int i = 0; i < sentences.length; i++) {
            double duration = sentences[i].split(" ").length * 0.5;
            segments.add(UploadedDocument.TranscriptSegment.builder()
                    .id(UUID.randomUUID().toString())
                    .text(sentences[i])
                    .startTime(time)
                    .endTime(time + duration)
                    .confidence(0.95)
                    .build());
            time += duration + 0.2;
        }

        return TranscriptionResult.builder()
                .text(mockText)
                .language("en")
                .duration(time)
                .segments(segments)
                .build();
    }
}
