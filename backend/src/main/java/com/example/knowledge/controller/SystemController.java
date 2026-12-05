package com.example.knowledge.controller;

import com.example.knowledge.service.SystemStatusService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class SystemController {

    @Autowired
    private SystemStatusService systemStatusService;

    @GetMapping("/health")
    public Map<String, String> health() {
        return systemStatusService.health();
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        return systemStatusService.dashboard();
    }
}
