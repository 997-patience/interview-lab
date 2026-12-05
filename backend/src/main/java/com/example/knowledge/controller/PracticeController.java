package com.example.knowledge.controller;

import com.example.knowledge.pojo.ChatRequest;
import com.example.knowledge.pojo.ChatResponse;
import com.example.knowledge.service.PracticeService;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PracticeController {

    @Autowired
    private PracticeService practiceService;

    /** 接收本轮练习，由 Service 检索资料并生成回复。 */
    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) throws JsonProcessingException {
        return practiceService.review(request);
    }
}
