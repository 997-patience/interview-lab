package com.example.knowledge.pojo;

import java.util.List;

public record ConversationMessage(long id, String role, String content, List<KnowledgeSource> sources, String createdAt) {
}
