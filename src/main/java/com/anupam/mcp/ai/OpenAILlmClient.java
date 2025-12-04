package com.anupam.mcp.ai;

import com.anupam.mcp.ai.chat.ChatCompletionRequest;
import com.anupam.mcp.ai.chat.ChatCompletionResult;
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

import java.util.List;
import java.util.Map;

@Component
public class OpenAILlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAILlmClient.class);

    @Value("${llm.api.key:}")
    private String apiKey;

    @Value("${llm.api.url:https://api.groq.com/openai/v1/chat/completions}")
    private String apiUrl;

    @Value("${llm.model:gpt-4o-mini}")
    private String model;

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public ChatCompletionResult chatCompletion(ChatCompletionRequest request) {
        HttpHeaders headers = new HttpHeaders();
        boolean hasKey = apiKey != null && !apiKey.isBlank();
        if (hasKey) {
            headers.set("Authorization", "Bearer " + apiKey);
        }
        headers.setContentType(MediaType.APPLICATION_JSON);

        String promptPreview = request.getPrompt() == null ? "" : (request.getPrompt().length() > 300 ? request.getPrompt().substring(0, 300) + "..." : request.getPrompt());

        Map<String, Object> requestBody = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "user", "content", request.getPrompt())
                ),
                "max_tokens", request.getMaxTokens(),
                "temperature", request.getTemperature()
        );

        if (log.isDebugEnabled()) {
            log.debug("LLM request: url={}, model={}, hasApiKey={}, promptPreview={}", apiUrl, model, hasKey, promptPreview);
            try {
                log.debug("LLM request body (trimmed): {}", requestBody);
            } catch (Exception e) {
                log.debug("Failed to stringify request body for debug: {}", e.getMessage());
            }
        }

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(apiUrl, HttpMethod.POST, entity, Map.class);
            if (log.isDebugEnabled()) {
                log.debug("LLM response status={} body={}", response.getStatusCodeValue(), response.getBody());
            }
            return parseResponse(response.getBody());
        } catch (HttpStatusCodeException e) {
            String body = e.getResponseBodyAsString();
            int status = e.getRawStatusCode();
            log.error("LLM API error status={}, body={}", status, body);
            throw new RuntimeException("LLM API returned status=" + status + ", body=" + body, e);
        } catch (Exception e) {
            log.error("LLM client request failed: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to call LLM API: " + e.getMessage(), e);
        }
    }

    @SuppressWarnings("unchecked")
    private ChatCompletionResult parseResponse(Map<String, Object> responseBody) {
        if (responseBody == null) {
            ChatCompletionResult empty = new ChatCompletionResult();
            empty.setContent("{}");
            return empty;
        }

        try {
            List<Map<String, Object>> choices = (List<Map<String, Object>>) responseBody.get("choices");
            if (choices == null || choices.isEmpty()) {
                ChatCompletionResult empty = new ChatCompletionResult();
                empty.setContent("{}");
                return empty;
            }
            Map<String, Object> first = choices.get(0);
            Object msgObj = first.get("message");
            if (msgObj instanceof Map) {
                Map<String, Object> message = (Map<String, Object>) msgObj;
                String content = (String) message.get("content");
                ChatCompletionResult result = new ChatCompletionResult();
                result.setContent(content != null ? content : "{}");
                return result;
            }
        } catch (Exception e) {
            // Fallthrough to empty
            log.debug("Failed to parse LLM response body: {}", e.getMessage());
        }

        ChatCompletionResult empty = new ChatCompletionResult();
        empty.setContent("{}");
        return empty;
    }
}
