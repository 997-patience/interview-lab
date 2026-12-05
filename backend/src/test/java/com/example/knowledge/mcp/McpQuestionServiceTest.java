package com.example.knowledge.mcp;

import com.example.knowledge.service.impl.McpQuestionServiceimpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class McpQuestionServiceTest {

    @TempDir
    Path directory;

    @Test
    void disabledDoesNotRequireServerJar() {
        var service = new McpQuestionServiceimpl(
                new ObjectMapper(), false, directory.resolve("missing.jar").toString());
        var response = service.search("Redis");
        assertFalse(response.enabled());
        assertFalse(response.available());
        assertTrue(response.questions().isEmpty());
    }

    @Test
    void missingJarIsReportedWithoutBreakingApplication() {
        var service = new McpQuestionServiceimpl(
                new ObjectMapper(), true, directory.resolve("missing.jar").toString());
        var response = service.search("Redis");
        assertTrue(response.enabled());
        assertFalse(response.available());
        assertTrue(response.message().contains("找不到"));
        assertTrue(response.questions().isEmpty());
    }
}
