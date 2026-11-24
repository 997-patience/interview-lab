package local.interview.mcp;

import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CountDownLatch;


/** 本地固定题库的只读 MCP 服务，通信交给 MCP Java SDK。 */
public final class InterviewMcpServer {
    private record Question(String id, String topic, String question, String reference) { }

    private static final List<Question> QUESTIONS = List.of(
        new Question("java-01", "Java", "HashMap 的基本工作原理是什么？", "HashMap 通过键的哈希值定位桶；冲突时在桶内处理。理解扩容、equals 与 hashCode 的契约，以及线程安全边界。具体实现和树化条件应以所用 JDK 源码为准。"),
        new Question("java-02", "Java", "synchronized 和 volatile 有什么区别？", "volatile 可提供可见性及有序性方面的保证，但不能让复合读改写操作自动具备原子性；synchronized 通过互斥和内存可见性保护临界区。"),
        new Question("spring-01", "Spring Boot", "Spring 声明式事务为什么有时不生效？", "先检查事务管理器、异常回滚规则和调用路径；默认基于代理时，同一个对象内部直接调用被代理方法可能绕过事务拦截。"),
        new Question("mysql-01", "MySQL", "数据库索引为什么可以加快查询？", "索引提供辅助查找的数据结构，可能减少需要扫描的数据；是否使用索引和实际效果应结合执行计划、选择性与写入成本分析。"),
        new Question("redis-01", "Redis", "更新数据库时为什么要考虑缓存失效？", "数据库与缓存分别更新，执行顺序、并发读取或失败都可能导致旧数据；需要结合业务一致性要求设计失效、重试与过期策略。")
    );

    private static McpSchema.CallToolResult ok(String text) {
        return new McpSchema.CallToolResult(text, false);
    }

    public static void main(String[] args) throws InterruptedException {
        // stdout 只供 MCP JSON-RPC 消息使用；日志由 slf4j-simple 写入 stderr。
        CountDownLatch inputClosed = new CountDownLatch(1);
        InputStream input = new FilterInputStream(System.in) {
            @Override public int read() throws IOException {
                int result = super.read(); if (result == -1) inputClosed.countDown(); return result;
            }
            @Override public int read(byte[] b, int off, int len) throws IOException {
                int result = in.read(b, off, len); if (result == -1) inputClosed.countDown(); return result;
            }
        };
        var transport = new StdioServerTransportProvider(new ObjectMapper(), input, System.out);
        var listTool = new McpSchema.Tool("list_questions", "按可选关键词列出本地示例 Java 面试题。只返回题目摘要，不读取用户数据。", """
            {"type":"object","properties":{"keyword":{"type":"string","description":"可选关键词，匹配题目或主题"}},"additionalProperties":false}
            """);
        var getTool = new McpSchema.Tool("get_question", "按题目 ID 查看本地示例题和参考要点。内容仅供学习并需结合官方资料核对。", """
            {"type":"object","properties":{"id":{"type":"string","description":"题目 ID，例如 java-01"}},"required":["id"],"additionalProperties":false}
            """);
        var server = McpServer.sync(transport)
            .serverInfo("interview-reference-questions", "1.0.0")
            .instructions("固定示例题库，供学习参考；不访问主应用、用户私有资料或网络。")
            .capabilities(McpSchema.ServerCapabilities.builder().tools(false).build())
            .tool(listTool, (exchange, arguments) -> list(arguments))
            .tool(getTool, (exchange, arguments) -> get(arguments))
            .build();
        try { inputClosed.await(); }
        finally { server.closeGracefully(); }
    }

    private static McpSchema.CallToolResult list(Map<String, Object> args) {
        Object raw = args.get("keyword");
        if (raw != null && !(raw instanceof String)) return new McpSchema.CallToolResult("keyword 必须是字符串", true);
        String keyword = raw == null ? "" : ((String) raw).strip().toLowerCase(Locale.ROOT);
        List<Map<String, String>> matched = QUESTIONS.stream()
            .filter(q -> (q.topic() + " " + q.question()).toLowerCase(Locale.ROOT).contains(keyword))
            .map(q -> Map.of("id", q.id(), "topic", q.topic(), "question", q.question())).toList();
        try { return ok(new ObjectMapper().writeValueAsString(matched)); }
        catch (com.fasterxml.jackson.core.JsonProcessingException e) { return new McpSchema.CallToolResult("无法序列化题库数据", true); }
    }

    private static McpSchema.CallToolResult get(Map<String, Object> args) {
        Object id = args.get("id");
        if (!(id instanceof String value) || value.isBlank()) return new McpSchema.CallToolResult("请提供非空题目 id", true);
        return QUESTIONS.stream().filter(q -> q.id().equals(value)).findFirst()
            .map(q -> ok(q.id() + " | " + q.topic() + "\n题目：" + q.question() + "\n参考要点：" + q.reference() + "\n注意：这是示例题库，不代表权威标准答案。"))
            .orElseGet(() -> new McpSchema.CallToolResult("未找到题目：" + value, true));
    }
}
