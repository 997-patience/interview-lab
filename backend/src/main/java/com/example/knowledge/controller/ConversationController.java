package com.example.knowledge.controller;

import com.example.knowledge.pojo.ConversationMessage;
import com.example.knowledge.pojo.ConversationSummary;
import com.example.knowledge.service.ConversationService;
import org.springframework.beans.factory.annotation.Autowired;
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
@RequestMapping("/api/conversations")
public class ConversationController {

    @Autowired
    private ConversationService conversationService;

    @GetMapping
    public List<ConversationSummary> listConversations() {
        return conversationService.list();
    }

    /** 创建一段练习会话，标题可以省略。 */
    @PostMapping
    public ConversationSummary createConversation(@RequestBody(required = false) Map<String, Object> body) {
        String title = body == null || !body.containsKey("title") ? "" : Objects.toString(body.get("title"));
        return conversationService.create(title);
    }

    @GetMapping("/{id}/messages")
    public List<ConversationMessage> messages(@PathVariable long id) {
        return conversationService.messages(id);
    }
}
