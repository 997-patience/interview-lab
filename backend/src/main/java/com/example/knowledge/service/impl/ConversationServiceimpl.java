package com.example.knowledge.service.impl;

import com.example.knowledge.mapper.ConversationMapper;
import com.example.knowledge.pojo.Conversation;
import com.example.knowledge.pojo.ConversationMessage;
import com.example.knowledge.pojo.ConversationSummary;
import com.example.knowledge.pojo.KnowledgeSource;
import com.example.knowledge.service.ConversationService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
public class ConversationServiceimpl implements ConversationService {
    private static final String DEFAULT_TITLE = "新练习";
    private static final int HISTORY_LIMIT = 6;

    @Autowired
    private ConversationMapper conversationMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public List<ConversationSummary> list() {
        return conversationMapper.findAll();
    }

    @Override
    public ConversationSummary create(String requestedTitle) {
        String title = Objects.toString(requestedTitle, "").strip();
        if (title.isEmpty()) {
            title = DEFAULT_TITLE;
        }
        if (title.length() > 100) {
            title = title.substring(0, 100);
        }
        Conversation conversation = new Conversation(title);
        conversationMapper.insert(conversation);
        long id = Objects.requireNonNull(conversation.getId());
        return conversationMapper.findById(id);
    }

    @Override
    public void requireConversation(long id) {
        if (!conversationMapper.exists(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "练习记录不存在");
        }
    }

    @Override
    public List<ConversationMessage> messages(long id) {
        requireConversation(id);
        return conversationMapper.findMessages(id).stream()
                .map(row -> new ConversationMessage(row.id(), row.role(), row.content(),
                        readSources(row.sources()), row.createdAt()))
                .toList();
    }

    @Override
    public List<String> recentMessages(long id) {
        return conversationMapper.findRecentMessages(id, HISTORY_LIMIT).stream()
                .map(message -> message.role() + ": " + message.content())
                .toList();
    }

    @Override
    @Transactional
    public void saveTurn(long id, String question, String answer, List<KnowledgeSource> sources)
            throws JsonProcessingException {
        String serializedSources = objectMapper.writeValueAsString(sources);
        conversationMapper.insertMessage(id, "user", question, "[]");
        conversationMapper.insertMessage(id, "assistant", answer, serializedSources);
        conversationMapper.replaceTitle(id, DEFAULT_TITLE, question.substring(0, Math.min(question.length(), 30)));
    }

    private List<KnowledgeSource> readSources(String value) {
        try {
            return Objects.requireNonNullElse(
                    objectMapper.readValue(value, new TypeReference<List<KnowledgeSource>>() {}), List.of());
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }
}
