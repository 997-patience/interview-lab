package com.example.knowledge.service;

import com.example.knowledge.cache.KnowledgeSearchCache;
import com.example.knowledge.mapper.ConversationMapper;
import com.example.knowledge.mapper.DocumentMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class SystemStatusService {
    @Autowired
    private DocumentMapper documents;
    @Autowired
    private ConversationMapper conversations;
    @Autowired
    private KnowledgeSearchCache cache;
    @Autowired
    private ModelSettingsService modelSettings;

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
