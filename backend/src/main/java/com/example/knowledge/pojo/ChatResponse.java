package com.example.knowledge.pojo;

import java.util.List;

public record ChatResponse(long conversationId, String answer, List<KnowledgeSource> sources, String mode) {
}
