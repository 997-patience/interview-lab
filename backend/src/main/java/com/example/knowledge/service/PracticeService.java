package com.example.knowledge.service;

import com.example.knowledge.ai.InterviewFeedbackClient;
import com.example.knowledge.pojo.ChatRequest;
import com.example.knowledge.pojo.ChatResponse;
import com.example.knowledge.pojo.KnowledgeSource;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
public class PracticeService {
    private final ConversationService conversations;
    private final KnowledgeSearchService search;
    private final ModelSettingsService modelSettings;
    private final InterviewFeedbackClient feedback;

    public PracticeService(ConversationService conversations, KnowledgeSearchService search,
                           ModelSettingsService modelSettings, InterviewFeedbackClient feedback) {
        this.conversations = conversations;
        this.search = search;
        this.modelSettings = modelSettings;
        this.feedback = feedback;
    }

    public ChatResponse review(ChatRequest request) throws JsonProcessingException {
        String question = Objects.toString(request.question(), "").strip();
        if (question.isEmpty() || question.length() > 4000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请输入 1 到 4000 字的练习内容");
        }
        long conversationId = request.conversationId() == null
                ? conversations.create(null).id()
                : request.conversationId();
        conversations.requireConversation(conversationId);

        String searchQuery = Objects.toString(request.searchQuery(), "").strip();
        if (searchQuery.length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "检索问题不能超过 1000 字");
        }
        List<KnowledgeSource> sources = search.search(searchQuery.isBlank() ? question : searchQuery);
        ChatModel model = modelSettings.currentModel();

        String answer;
        if (sources.isEmpty()) {
            answer = "当前资料库中没有检索到相关内容。请先上传面试资料，或换一种问法。";
        } else if (model == null) {
            answer = excerpt(sources);
        } else {
            answer = feedback.generate(model, question, sources, conversations.recentMessages(conversationId));
        }

        conversations.saveTurn(conversationId, question, answer, sources);
        return new ChatResponse(conversationId, answer, sources, model == null ? "demo" : "ai");
    }

    private String excerpt(List<KnowledgeSource> sources) {
        var text = new StringBuilder("【资料摘录模式】尚未配置大模型，以下是相关原文，不是对你回答的智能评价：\n\n");
        for (int i = 0; i < sources.size(); i++) {
            text.append("[").append(i + 1).append("] ").append(sources.get(i).content()).append("\n\n");
        }
        return text.toString().strip();
    }
}
