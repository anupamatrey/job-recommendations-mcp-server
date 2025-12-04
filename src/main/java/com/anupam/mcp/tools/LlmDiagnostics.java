package com.anupam.mcp.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.ai.tool.annotation.Tool;

import java.util.List;
import java.util.Map;

/**
 * Diagnostic tool to inspect LLM-related runtime config and perform a small probe request.
 * Call from Claude Desktop to see the provider's raw response (status + body) and current config.
 */
@Component
public class LlmDiagnostics {
    private static final Logger log = LoggerFactory.getLogger(LlmDiagnostics.class);

    @Value("${llm.api.key:}")
    private String apiKey;

    @Value("${llm.api.url:https://api.groq.com/openai/v1/chat/completions}")
    private String apiUrl;

    @Value("${llm.model:}")
    private String model;

    private final RestTemplate restTemplate = new RestTemplate();

    @Tool(name = "llm_diagnostics", description = "Return runtime LLM config and perform a small probe to the LLM endpoint (returns status and body)")
    public Map<String, Object> runDiagnostics() {
        boolean hasKey = apiKey != null && !apiKey.isBlank();
        String maskedKey = hasKey ? "****" + (apiKey.length() > 4 ? apiKey.substring(apiKey.length() - 4) : "") : "(none)";

        Map<String, Object> result = Map.of(
                "model", model == null ? "(not set)" : model,
                "apiUrl", apiUrl,
                "hasApiKey", hasKey,
                "apiKeyMasked", maskedKey
        );

        // Log invocation marker so it's visible in logs
        log.info("LLM-DIAG invoked: model={}, apiUrl={}, hasApiKey={}", model, apiUrl, hasKey);

        // perform a lightweight probe - minimal prompt to elicit an error or health response from provider
        HttpHeaders headers = new HttpHeaders();
        if (hasKey) {
            headers.set("Authorization", "Bearer " + apiKey);
        }
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> requestBody = Map.of(
                "model", model == null ? "" : model,
                "messages", List.of(Map.of("role", "user", "content", "hello")),
                "max_tokens", 1
        );

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(apiUrl, HttpMethod.POST, entity, Map.class);
            log.info("LLM-DIAG probe response status={} body={}", response.getStatusCodeValue(), response.getBody());
            return Map.of(
                    "config", result,
                    "probeStatus", response.getStatusCodeValue(),
                    "probeBody", response.getBody()
            );
        } catch (HttpStatusCodeException e) {
            String body = e.getResponseBodyAsString();
            int status = e.getRawStatusCode();
            log.warn("LLM probe returned error status={}, body={}", status, body);
            return Map.of(
                    "config", result,
                    "probeStatus", status,
                    "probeBody", body
            );
        } catch (Exception e) {
            log.warn("LLM probe failed: {}", e.getMessage(), e);
            return Map.of(
                    "config", result,
                    "probeError", e.getClass().getSimpleName(),
                    "probeMessage", e.getMessage()
            );
        }
    }
}
