package com.anupam.mcp.service;

import com.anupam.mcp.ai.LlmClient;
import com.anupam.mcp.ai.chat.ChatCompletionRequest;
import com.anupam.mcp.ai.chat.ChatCompletionResult;
import com.anupam.mcp.util.JsonUtils;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.FileInputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Minimal resume service. Responsibilities:
 *  - store raw resume (S3/local) => TODO
 *  - extract text from file (Apache Tika / PDFBox) => TODO
 *  - call LLM (Groq via Spring AI) to produce structured JSON summary => implemented via llmClient
 *  - produce embedding (call EmbeddingService) and store into VectorStoreService
 */
@Service
public class ResumeService {
    private static final Logger log = LoggerFactory.getLogger(ResumeService.class);

    @Autowired
    private LlmClient llmClient;

    @Autowired
    private EmbeddingService embeddingService;

    @Autowired
    private VectorStoreService vectorStoreService;

    // In-memory store for demo; replace with DB persistence.
    private final Map<String, Map<String, Object>> summaries = new HashMap<>();

    public Map<String, Object> handleResumeUploadAndSummarize(String filePath, String text, String userId) throws Exception {
        log.info("Processing resume - filePath: {}, hasText: {}, userId: {}", filePath, text != null, userId);
        
        String resumeText;
        if (filePath != null && !filePath.isBlank()) {
            log.info("Extracting text from Word document: {}", filePath);
            resumeText = extractTextFromWordDocument(filePath);
            log.info("Extracted {} characters from document", resumeText.length());
        } else if (text != null && !text.isBlank()) {
            log.info("Using provided text ({} characters)", text.length());
            resumeText = text;
        } else {
            throw new IllegalArgumentException("Either filePath or text must be provided");
        }

        // Create resumeId
        String resumeId = UUID.randomUUID().toString();

        // Call LLM to produce structured summary JSON
        String prompt = buildResumeExtractionPrompt(resumeText);
        ChatCompletionRequest request = ChatCompletionRequest.builder()
                .messages(m -> m.role("user").content(prompt))
                .maxTokens(800)
                .temperature(0.0)
                .build();

        ChatCompletionResult result = llmClient.chatCompletion(request);
        String summaryJson = result.getChoices().get(0).getMessage().getContent();

        // Attempt to parse JSON (best-effort). If parsing fails, store raw summary text.
        Map<String, Object> parsed;
        try {
            parsed = JsonUtils.parseJsonToMap(summaryJson);
        } catch (Exception e) {
            parsed = new HashMap<>();
            parsed.put("summary_text", summaryJson);
        }

        // Create embedding for the summary (embeddingService may call local embedder or Groq embeddings)
        String embeddingText = parsed.containsKey("summary_text") ? (String) parsed.get("summary_text") : summaryJson;
        List<Float> vector = embeddingService.embed(embeddingText);

        // Store to vector DB and local metadata store
        vectorStoreService.upsertResume(resumeId, vector, Map.of(
                "userId", userId,
                "raw_text_snippet", resumeText.substring(0, Math.min(1200, resumeText.length()))
        ));

        parsed.put("resumeId", resumeId);
        parsed.put("status", "processed");

        // Persist summary in-memory (replace with RDBMS/NoSQL in prod)
        summaries.put(resumeId, parsed);

        return parsed;
    }

    public Map<String, Object> getSummary(String resumeId) {
        return summaries.getOrDefault(resumeId, Map.of("error", "not_found"));
    }

    private String buildResumeExtractionPrompt(String resumeText) {
        return """
                Extract a JSON object with the following fields from the resume text:
                {
                  "name": "",
                  "title": "",
                  "years_experience": 0,
                  "skills": ["..."],
                  "domains": ["cloud", "payments", ...],
                  "summary_text": "...short paragraph...",
                  "locations": ["Finland", "Remote"],
                  "visa_status": "needs_sponsorship|citizen|PR"
                }
                Input Resume:
                """ + resumeText + "\n\nReturn ONLY valid JSON.";
    }

    private String extractTextFromWordDocument(String filePath) throws Exception {
        try (FileInputStream fis = new FileInputStream(filePath);
             XWPFDocument document = new XWPFDocument(fis)) {
            return document.getParagraphs().stream()
                    .map(XWPFParagraph::getText)
                    .collect(Collectors.joining("\n"));
        }
    }
}
