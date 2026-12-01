package com.example.knowledge.service;

import com.example.knowledge.cache.KnowledgeSearchCache;
import com.example.knowledge.mapper.ConversationMapper;
import com.example.knowledge.mapper.DocumentMapper;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class SystemStatusService {
    private final DocumentMapper documents;
    private final ConversationMapper conversations;
    private final KnowledgeSearchCache cache;
    private final ModelSettingsService modelSettings;

    public SystemStatusService(DocumentMapper documents, ConversationMapper conversations,
                               KnowledgeSearchCache cache, ModelSettingsService modelSettings) {
        this.documents = documents;
        this.conversations = conversations;
        this.cache = cache;
        this.modelSettings = modelSettings;
    }

    public Map<String, String> health() {
        return Map.of("status", "ok", "mode", mode(), "redis", cache.status());
    }

    public Map<String, Object> dashboard() {
        return Map.of("documents", documents.countDocuments(), "chunks", documents.countChunks(),
                "conversations", conversations.countConversations(), "messages", conversations.countMessages(),
                "mode", mode(), "redis", cache.status());
    }

    private String mode() {
        return modelSettings.currentModel() == null ? "demo" : "ai";
    }
}
