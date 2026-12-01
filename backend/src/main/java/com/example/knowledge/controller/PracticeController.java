package com.example.knowledge.controller;

import com.example.knowledge.pojo.ChatRequest;
import com.example.knowledge.pojo.ChatResponse;
import com.example.knowledge.pojo.ConversationMessage;
import com.example.knowledge.pojo.ConversationSummary;
import com.example.knowledge.service.ConversationService;
import com.example.knowledge.service.PracticeService;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api")
public class PracticeController {
    private final ConversationService conversations;
    private final PracticeService practice;

    public PracticeController(ConversationService conversations, PracticeService practice) {
        this.conversations = conversations;
        this.practice = practice;
    }

    @GetMapping("/conversations")
    public List<ConversationSummary> listConversations() {
        return conversations.list();
    }

    @PostMapping("/conversations")
    public ConversationSummary createConversation(@RequestBody(required = false) Map<String, Object> body) {
        String title = body == null || !body.containsKey("title") ? "" : Objects.toString(body.get("title"));
        return conversations.create(title);
    }

    @GetMapping("/conversations/{id}/messages")
    public List<ConversationMessage> messages(@PathVariable long id) {
        return conversations.messages(id);
    }

    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) throws JsonProcessingException {
        return practice.review(request);
    }
}
