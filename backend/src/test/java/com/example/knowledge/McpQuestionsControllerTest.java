package com.example.knowledge;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class McpQuestionsControllerTest {

    @TempDir
    Path directory;

    @Test
    void disabledDoesNotRequireServerJar() {
        var endpoint = new McpQuestionsController(
                new ObjectMapper(), false, directory.resolve("missing.jar").toString());
        var response = endpoint.questions("Redis");
        assertFalse(response.enabled());
        assertFalse(response.available());
        assertTrue(response.questions().isEmpty());
    }

    @Test
    void missingJarIsReportedWithoutBreakingApplication() {
        var endpoint = new McpQuestionsController(
                new ObjectMapper(), true, directory.resolve("missing.jar").toString());
        var response = endpoint.questions("Redis");
        assertTrue(response.enabled());
        assertFalse(response.available());
        assertTrue(response.message().contains("找不到"));
        assertTrue(response.questions().isEmpty());
    }
}
