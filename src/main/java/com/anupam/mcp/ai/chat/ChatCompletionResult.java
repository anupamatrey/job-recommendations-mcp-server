package com.anupam.mcp.ai.chat;

import java.util.List;

/** Minimal stub for ChatCompletionResult used in ResumeService. */
public class ChatCompletionResult {
    private String content = "{}";

    public List<Choice> getChoices() { return List.of(new Choice()); }

    public void setContent(String content) { this.content = content; }

    public static class Choice {
        public Message getMessage() { return new Message(); }
    }

    public static class Message {
        public String getContent() { return "{}"; }
    }

    @Override
    public String toString() { return content; }
}
