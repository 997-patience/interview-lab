package com.example.knowledge;

import com.example.knowledge.pojo.ModelSettingsRequest;
import com.example.knowledge.service.impl.ModelSettingsServiceimpl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:modelsettings;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.ai.model.chat=none"})
@AutoConfigureMockMvc
class ModelSettingsFlowTest {
    private static final Path SETTINGS = createPath();

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper mapper;
    @Autowired
    ObjectProvider<ChatModel> modelProvider;

    private static Path createPath() {
        try {
            return Files.createTempDirectory("model-settings-test-").resolve("settings.json");
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.model-settings-path", () -> SETTINGS.toString());
    }

    @Test
    void settingsApplyImmediatelyAndDoNotExposeSecret() throws Exception {
        String key = "test-secret-only-for-local-server";
        AtomicReference<String> auth = new AtomicReference<>();
        AtomicReference<String> requestBody = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            auth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = ("{\"id\":\"test\",\"object\":\"chat.completion\",\"created\":1," +
                    "\"model\":\"local-test\",\"choices\":[{\"index\":0,\"finish_reason\":\"stop\"," +
                    "\"message\":{\"role\":\"assistant\",\"content\":\"本地模拟模型点评。[1]\"}}]," +
                    "\"usage\":{\"prompt_tokens\":1,\"completion_tokens\":1,\"total_tokens\":2}}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort();
            String payload = mapper.writeValueAsString(new ModelSettingsRequest(url, "local-test", key, true));
            mvc.perform(put("/api/settings/model").header("Host", "127.0.0.1:8080")
                            .header("Origin", "http://127.0.0.1:5173").contentType(MediaType.APPLICATION_JSON).content(payload))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.hasApiKey").value(true))
                    .andExpect(jsonPath("$.apiKey").doesNotExist());
            mvc.perform(get("/api/health")).andExpect(jsonPath("$.mode").value("ai"));
            var file = new MockMultipartFile("file", "java.md", "text/markdown",
                    "HashMap 非线程安全。".getBytes(StandardCharsets.UTF_8));
            mvc.perform(multipart("/api/documents").file(file)).andExpect(status().isOk());
            mvc.perform(post("/api/chat").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"question\":\"HashMap 是否线程安全\",\"searchQuery\":\"HashMap\"}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.answer").value("本地模拟模型点评。[1]"));
            assertEquals("Bearer " + key, auth.get());
            assertTrue(requestBody.get().contains("local-test"));
            String stored = Files.readString(SETTINGS);
            if (System.getProperty("os.name").toLowerCase().startsWith("windows")) {
                assertTrue(stored.contains("windows-dpapi"));
                assertFalse(stored.contains(key));
                assertFalse(stored.contains(java.util.Base64.getEncoder().encodeToString(key.getBytes(StandardCharsets.UTF_8))));
            }
            var reloaded = new ModelSettingsServiceimpl(mapper, modelProvider, SETTINGS.toString(),
                    "https://api.openai.com", "gpt-4o-mini", "unused");
            assertTrue(reloaded.view().hasApiKey());
            assertNotNull(reloaded.currentModel());
            String changedAddress = mapper.writeValueAsString(new ModelSettingsRequest("https://different.example", "model", "", true));
            mvc.perform(put("/api/settings/model").header("Host", "localhost:8080")
                            .contentType(MediaType.APPLICATION_JSON).content(changedAddress))
                    .andExpect(status().isBadRequest());
            assertEquals(url, reloaded.view().baseUrl());
            mvc.perform(get("/api/settings/model").header("Host", "evil.example:8080"))
                    .andExpect(status().isForbidden());
            mvc.perform(delete("/api/settings/model").header("Host", "localhost:8080")
                            .header("Origin", "http://localhost:65000"))
                    .andExpect(status().isForbidden());
            mvc.perform(delete("/api/settings/model").header("Host", "localhost:8080")
                            .header("Origin", "https://evil.example"))
                    .andExpect(status().isForbidden());
            mvc.perform(delete("/api/settings/model").header("Host", "localhost:8080"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.hasApiKey").value(false));
            assertFalse(Files.exists(SETTINGS));
            mvc.perform(get("/api/health")).andExpect(jsonPath("$.mode").value("demo"));
            String disabled = mapper.writeValueAsString(new ModelSettingsRequest(
                    "https://api.openai.com", "gpt-4o-mini", "", false));
            mvc.perform(put("/api/settings/model").header("Host", "localhost:8080")
                            .contentType(MediaType.APPLICATION_JSON).content(disabled))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.hasApiKey").value(false));
            var reloadedDisabled = new ModelSettingsServiceimpl(mapper, modelProvider, SETTINGS.toString(),
                    "https://api.openai.com", "gpt-4o-mini", "unused");
            assertNull(reloadedDisabled.currentModel());
            assertFalse(reloadedDisabled.view().hasApiKey());
        } finally {
            server.stop(0);
            Files.deleteIfExists(SETTINGS);
        }
    }
}
