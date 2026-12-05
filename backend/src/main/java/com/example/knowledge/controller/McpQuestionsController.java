package com.example.knowledge.controller;

import com.example.knowledge.pojo.McpQuestionResult;
import com.example.knowledge.service.McpQuestionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mcp")
public class McpQuestionsController {

    @Autowired
    private McpQuestionService mcpQuestionService;

    /** 在独立 MCP 服务的示例题库中查题。 */
    @GetMapping("/questions")
    public McpQuestionResult questions(@RequestParam(defaultValue = "") String keyword) {
        return mcpQuestionService.search(keyword);
    }
}
