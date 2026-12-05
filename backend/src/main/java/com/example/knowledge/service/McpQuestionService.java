package com.example.knowledge.service;

import com.example.knowledge.pojo.McpQuestionResult;

public interface McpQuestionService {
    /** 通过本地 MCP 服务检索示例面试题。 */
    McpQuestionResult search(String keyword);
}
