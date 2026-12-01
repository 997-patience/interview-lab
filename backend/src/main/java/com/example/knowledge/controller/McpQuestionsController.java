package com.example.knowledge.controller;

import com.example.knowledge.mcp.McpQuestionService;
import com.example.knowledge.pojo.McpQuestionResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class McpQuestionsController {
    @Autowired
    private McpQuestionService questions;

    @GetMapping("/api/mcp/questions")
    public McpQuestionResult questions(@RequestParam(defaultValue = "") String keyword) {
        return questions.search(keyword);
    }
}
