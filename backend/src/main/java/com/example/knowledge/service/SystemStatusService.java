package com.example.knowledge.service;

import java.util.Map;

public interface SystemStatusService {
    Map<String, String> health();

    Map<String, Object> dashboard();
}
