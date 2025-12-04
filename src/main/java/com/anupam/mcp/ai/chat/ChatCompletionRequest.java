package com.anupam.mcp.ai.chat;

import java.util.function.Consumer;

/** Minimal builder-style stub for ChatCompletionRequest used in ResumeService and OpenAILlmClient. */
public class ChatCompletionRequest {
    private String prompt;
    private int maxTokens = 800;
    private double temperature = 0.0;

    public String getPrompt() { return prompt; }
    public int getMaxTokens() { return maxTokens; }
    public double getTemperature() { return temperature; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final ChatCompletionRequest req = new ChatCompletionRequest();

        public Builder messages(Consumer<MessageBuilder> consumer) {
            MessageBuilder mb = new MessageBuilder();
            consumer.accept(mb);
            if (mb.content != null) {
                req.prompt = mb.content;
            }
            return this;
        }

        public Builder maxTokens(int max) { req.maxTokens = max; return this; }
        public Builder temperature(double t) { req.temperature = t; return this; }
        public ChatCompletionRequest build() { return req; }
    }

    public static class MessageBuilder {
        private String role;
        private String content;
        public MessageBuilder role(String role) { this.role = role; return this; }
        public MessageBuilder content(String content) { this.content = content; return this; }
    }
}
