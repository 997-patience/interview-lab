package com.example.knowledge.service;

import com.example.knowledge.pojo.ChatRequest;
import com.example.knowledge.pojo.ChatResponse;
import com.fasterxml.jackson.core.JsonProcessingException;

public interface PracticeService {
    /** 根据检索结果处理一轮练习，并保存会话记录。 */
    ChatResponse review(ChatRequest request) throws JsonProcessingException;
}
