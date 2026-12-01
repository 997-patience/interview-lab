package com.example.knowledge.pojo;

import java.util.List;

public record McpQuestionResult(boolean enabled, boolean available, List<McpQuestion> questions, String message) {
}
