package com.example.knowledge.controller;

import com.example.knowledge.service.SystemStatusService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class SystemController {
    private final SystemStatusService status;

    public SystemController(SystemStatusService status) {
        this.status = status;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return status.health();
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        return status.dashboard();
    }
}
