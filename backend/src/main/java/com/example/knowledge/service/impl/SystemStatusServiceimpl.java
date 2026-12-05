package com.example.knowledge.service.impl;

import com.example.knowledge.cache.KnowledgeSearchCache;
import com.example.knowledge.mapper.ConversationMapper;
import com.example.knowledge.mapper.DocumentMapper;
import com.example.knowledge.service.ModelSettingsService;
import com.example.knowledge.service.SystemStatusService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class SystemStatusServiceimpl implements SystemStatusService {
    @Autowired
    private DocumentMapper documentMapper;

    @Autowired
    private ConversationMapper conversationMapper;

    @Autowired
    private KnowledgeSearchCache knowledgeSearchCache;

    @Autowired
    private ModelSettingsService modelSettingsService;

    @Override
    public Map<String, String> health() {
        return Map.of("status", "ok", "mode", mode(), "redis", knowledgeSearchCache.status());
    }

    @Override
    public Map<String, Object> dashboard() {
        return Map.of("documents", documentMapper.countDocuments(), "chunks", documentMapper.countChunks(),
                "conversations", conversationMapper.countConversations(), "messages", conversationMapper.countMessages(),
                "mode", mode(), "redis", knowledgeSearchCache.status());
    }

    private String mode() {
        return modelSettingsService.currentModel() == null ? "demo" : "ai";
    }
}
