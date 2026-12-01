package com.example.knowledge.pojo;

public record ChatRequest(Long conversationId, String question, String searchQuery) {
}
