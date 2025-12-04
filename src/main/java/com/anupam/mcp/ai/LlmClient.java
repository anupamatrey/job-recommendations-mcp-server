package com.anupam.mcp.ai;

import com.anupam.mcp.ai.chat.ChatCompletionRequest;
import com.anupam.mcp.ai.chat.ChatCompletionResult;

/** Minimal LlmClient stub to allow compilation. Replace with Spring AI's LlmClient in real app. */
public interface LlmClient {
    ChatCompletionResult chatCompletion(ChatCompletionRequest request);
}

