package com.example.knowledge.service.impl;

import com.example.knowledge.pojo.McpQuestion;
import com.example.knowledge.pojo.McpQuestionResult;
import com.example.knowledge.service.McpQuestionService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.ServerParameters;
import io.modelcontextprotocol.client.transport.StdioClientTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;

/** Optional local demo: one read-only MCP subprocess per request. */
@Service
public class McpQuestionServiceimpl implements McpQuestionService {
    private static final Logger LOG = LoggerFactory.getLogger(McpQuestionServiceimpl.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final Semaphore slots = new Semaphore(2);
    private final ObjectMapper mapper;
    private final boolean enabled;
    private final String jar;

    @Autowired
    public McpQuestionServiceimpl(
            ObjectMapper mapper,
            @Value("${MCP_ENABLED:false}") boolean enabled,
            @Value("${MCP_SERVER_JAR:../interview-mcp-server/target/interview-mcp-server-1.0.0.jar}") String jar) {
        this.mapper = mapper;
        this.enabled = enabled;
        this.jar = jar;
    }

    @Override
    public McpQuestionResult search(String keyword) {
        if (!enabled) {
            return new McpQuestionResult(false, false, List.of(), "MCP 示例题服务未启用。可配置 MCP_ENABLED=true 后重启。");
        }
        if (keyword.length() > 100) {
            return new McpQuestionResult(true, false, List.of(), "关键词不能超过 100 字符。");
        }
        Path serverJar = Path.of(jar).toAbsolutePath().normalize();
        if (!Files.isRegularFile(serverJar)) {
            return new McpQuestionResult(true, false, List.of(), "找不到 MCP 服务 jar，请先构建并检查 MCP_SERVER_JAR。");
        }
        if (!slots.tryAcquire()) {
            return new McpQuestionResult(true, false, List.of(), "MCP 服务正忙，请稍后重试。");
        }

        try {
            // java and arguments are passed directly to ProcessBuilder by the SDK, never through a shell.
            String executable = Path.of(
                    System.getProperty("java.home"), "bin", isWindows() ? "java.exe" : "java").toString();
            var params = ServerParameters.builder(executable)
                    .args("-jar", serverJar.toString())
                    .build();
            var transport = new StdioClientTransport(params);
            try (McpSyncClient client = McpClient.sync(transport)
                    .initializationTimeout(TIMEOUT)
                    .requestTimeout(TIMEOUT)
                    .build()) {
                var init = client.initialize();
                if (!"2024-11-05".equals(init.protocolVersion())) {
                    return new McpQuestionResult(true, false, List.of(), "MCP 服务协议版本不兼容。");
                }
                boolean exists = client.listTools().tools().stream()
                        .anyMatch(t -> "list_questions".equals(t.name()));
                if (!exists) {
                    return new McpQuestionResult(true, false, List.of(), "MCP 服务未提供面试题查询工具。");
                }
                var response = client.callTool(new McpSchema.CallToolRequest(
                        "list_questions", Map.of("keyword", keyword.strip())));
                if (Boolean.TRUE.equals(response.isError())) {
                    return new McpQuestionResult(true, false, List.of(), "MCP 工具调用失败。");
                }
                var text = response.content().stream()
                        .filter(McpSchema.TextContent.class::isInstance)
                        .map(McpSchema.TextContent.class::cast)
                        .map(McpSchema.TextContent::text)
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("Missing MCP text result"));
                List<McpQuestion> questions = mapper.readValue(text, new TypeReference<List<McpQuestion>>() {
                });
                return new McpQuestionResult(true, true, questions, "来自本机独立 MCP 服务的固定示例题库。");
            }
        } catch (Exception e) {
            LOG.warn("MCP 示例题服务调用失败：{}", e.toString());
            return new McpQuestionResult(true, false, List.of(), "无法连接 MCP 服务或调用超时，请检查本地服务 jar 与 Java 环境。");
        } finally {
            slots.release();
        }
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win");
    }
}
