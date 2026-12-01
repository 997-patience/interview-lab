package com.example.knowledge.pojo;

public record KnowledgeSource(long documentId, String documentName, int chunk, String content, double score) {
}
