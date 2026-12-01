package local.interview.mcp.tool;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.spec.McpSchema;
import local.interview.mcp.service.QuestionService;

import java.util.Map;

public final class QuestionTools {
    public static final McpSchema.Tool LIST_QUESTIONS = new McpSchema.Tool(
            "list_questions",
            "按可选关键词列出本地示例 Java 面试题。只返回题目摘要，不读取用户数据。",
            """
            {"type":"object","properties":{"keyword":{"type":"string","description":"可选关键词，匹配题目或主题"}},"additionalProperties":false}
            """);

    public static final McpSchema.Tool GET_QUESTION = new McpSchema.Tool(
            "get_question",
            "按题目 ID 查看本地示例题和参考要点。内容仅供学习并需结合官方资料核对。",
            """
            {"type":"object","properties":{"id":{"type":"string","description":"题目 ID，例如 java-01"}},"required":["id"],"additionalProperties":false}
            """);

    private final QuestionService questions;
    private final ObjectMapper json;

    public QuestionTools(QuestionService questions, ObjectMapper json) {
        this.questions = questions;
        this.json = json;
    }

    public McpSchema.CallToolResult listQuestions(Map<String, Object> arguments) {
        Object keyword = arguments.get("keyword");
        if (keyword != null && !(keyword instanceof String)) {
            return new McpSchema.CallToolResult("keyword 必须是字符串", true);
        }
        var summaries = questions.search(keyword == null ? "" : (String) keyword).stream()
                .map(question -> Map.of("id", question.id(), "topic", question.topic(), "question", question.question()))
                .toList();
        try {
            return new McpSchema.CallToolResult(json.writeValueAsString(summaries), false);
        } catch (JsonProcessingException e) {
            return new McpSchema.CallToolResult("无法序列化题库数据", true);
        }
    }

    public McpSchema.CallToolResult getQuestion(Map<String, Object> arguments) {
        Object id = arguments.get("id");
        if (!(id instanceof String value) || value.isBlank()) {
            return new McpSchema.CallToolResult("请提供非空题目 id", true);
        }
        return questions.findById(value)
                .map(question -> new McpSchema.CallToolResult(
                        question.id() + " | " + question.topic()
                                + "\n题目：" + question.question()
                                + "\n参考要点：" + question.reference()
                                + "\n注意：这是示例题库，不代表权威标准答案。",
                        false))
                .orElseGet(() -> new McpSchema.CallToolResult("未找到题目：" + value, true));
    }
}
