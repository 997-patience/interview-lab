package local.interview.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema;
import local.interview.mcp.repository.QuestionCatalog;
import local.interview.mcp.service.QuestionService;
import local.interview.mcp.service.impl.QuestionServiceimpl;
import local.interview.mcp.tool.QuestionTools;
import local.interview.mcp.transport.CloseAwareInputStream;

/** 本地固定题库的只读 MCP 服务入口。 */
public final class InterviewMcpServer {
    public static void main(String[] args) throws InterruptedException {
        var json = new ObjectMapper();
        QuestionService questions = new QuestionServiceimpl(QuestionCatalog.questions());
        var tools = new QuestionTools(questions, json);

        // 标准输出只写 MCP 消息，运行日志由 slf4j-simple 写入标准错误。
        var input = new CloseAwareInputStream(System.in);
        var transport = new StdioServerTransportProvider(json, input, System.out);
        var server = McpServer.sync(transport)
                .serverInfo("interview-reference-questions", "1.0.0")
                .instructions("固定示例题库，供学习参考；不访问主应用、用户私有资料或网络。")
                .capabilities(McpSchema.ServerCapabilities.builder().tools(false).build())
                .tool(QuestionTools.LIST_QUESTIONS, (exchange, arguments) -> tools.listQuestions(arguments))
                .tool(QuestionTools.GET_QUESTION, (exchange, arguments) -> tools.getQuestion(arguments))
                .build();

        try {
            input.awaitEndOfInput();
        } finally {
            server.closeGracefully();
        }
    }
}
