package com.example.knowledge.service;

import com.example.knowledge.mapper.ConversationMapper;
import com.example.knowledge.pojo.ConversationMessage;
import com.example.knowledge.pojo.ConversationSummary;
import com.example.knowledge.pojo.KnowledgeSource;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
public class ConversationService {
    private static final String DEFAULT_TITLE = "新练习";
    private static final int HISTORY_LIMIT = 6;

    private final ConversationMapper conversations;
    private final ObjectMapper json;

    public ConversationService(ConversationMapper conversations, ObjectMapper json) {
        this.conversations = conversations;
        this.json = json;
    }

    public List<ConversationSummary> list() {
        return conversations.findAll();
    }

    public ConversationSummary create(String requestedTitle) {
        String title = Objects.toString(requestedTitle, "").strip();
        if (title.isEmpty()) {
            title = DEFAULT_TITLE;
        }
        if (title.length() > 100) {
            title = title.substring(0, 100);
        }
        return conversations.findById(conversations.insert(title));
    }

    public void requireConversation(long id) {
        if (!conversations.exists(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "练习记录不存在");
        }
    }

    public List<ConversationMessage> messages(long id) {
        requireConversation(id);
        return conversations.findMessages(id).stream()
                .map(row -> new ConversationMessage(row.id(), row.role(), row.content(),
                        readSources(row.sources()), row.createdAt()))
                .toList();
    }

    public List<String> recentMessages(long id) {
        return conversations.findRecentMessageTexts(id, HISTORY_LIMIT);
    }

    @Transactional
    public void saveTurn(long id, String question, String answer, List<KnowledgeSource> sources)
            throws JsonProcessingException {
        String serializedSources = json.writeValueAsString(sources);
        conversations.insertMessage(id, "user", question, "[]");
        conversations.insertMessage(id, "assistant", answer, serializedSources);
        conversations.replaceTitle(id, DEFAULT_TITLE, question.substring(0, Math.min(question.length(), 30)));
    }

    private List<KnowledgeSource> readSources(String value) {
        try {
            return Objects.requireNonNullElse(
                    json.readValue(value, new TypeReference<List<KnowledgeSource>>() {}), List.of());
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }
}
