# 独立 MCP 面试题服务（本地示例）

这是一个可由 MCP 客户端作为子进程启动的 **stdio MCP 服务**，使用 MCP Java SDK 0.10.0。它作为独立进程运行，已通过主应用的可选 MCP 客户端接入；不会读取主应用的题库、个人资料或网络。服务内置 5 道简短示例题，参考要点仅供学习，应结合权威资料核对。

测试时服务协商的 MCP 版本为 **2024-11-05**；客户端必须支持这一版本，否则不能连接。工具清单固定、仅供读取：

- `list_questions`：可选 `keyword`，按题目或主题匹配，返回 ID、方向和题目。
- `get_question`：必填 `id`，返回该题与参考要点；未找到时返回工具错误。

不需要 AI 模型、密钥、数据库或 Redis。本服务没有写工具、没有多用户权限功能，也没有对外网络端口。

## 源码分包

启动入口 `InterviewMcpServer` 负责装配组件、注册工具和关闭服务。

| 包 | 职责 |
| --- | --- |
| `tool` | 定义 MCP 工具及参数，将查询结果转换为协议响应 |
| `service / service.impl` | 定义查题接口，实现关键词筛选和按 ID 查询 |
| `repository` | 保存内置示例题 |
| `pojo` | 定义题目数据 |
| `transport` | 监听标准输入结束，配合关闭 stdio 服务 |

## 环境与构建

需要 JDK 17 或更高版本；Maven wrapper 首次运行可能需要下载 Maven 和依赖。

PowerShell 在本目录运行：

```powershell
.\mvnw.cmd -q package
```

生成可直接运行的 `target\interview-mcp-server-1.0.0.jar`。MCP 客户端配置一般需要以下可执行命令和参数（配置格式以具体客户端文档为准）：

```json
{
  "command": "java",
  "args": ["-jar", "/absolute/path/to/interview-mcp-server/target/interview-mcp-server-1.0.0.jar"]
}
```

`java` 可以替换为本机 Java 可执行文件的绝对路径。不要通过 `mvnw` 启动 stdio 服务，因为构建日志可能混入协议输出。服务标准输出只写 MCP 消息，日志写入标准错误。标准输入关闭时进程退出。

## 验证

需要 Python 3。脚本启动真实 Java 子进程，通过 stdin/stdout 完成 `initialize`、`notifications/initialized`、`tools/list`、两个 `tools/call`、不存在题目的错误处理，并验证标准输入关闭后退出：

```powershell
python src\test\python\verify_stdio.py
```

另已通过主应用和浏览器验证真实联调：主应用调用只读工具并显示 Redis 示例题。没有验证其他桌面客户端，也不代表对所有 MCP 可选能力的完整兼容。

## 主应用接入与配置

主应用 `../backend` 已提供可选接口 `GET /api/mcp/questions?keyword=Redis`。它通过 MCP Java SDK 启动本服务子进程，初始化并发现工具，然后调用 `list_questions`。服务默认关闭；先构建本服务，再切换到 `../backend` 目录，在**启动主应用之前**配置：

```powershell
$env:MCP_ENABLED = 'true'
$env:MCP_SERVER_JAR = (Resolve-Path '../interview-mcp-server/target/interview-mcp-server-1.0.0.jar').Path
```

主应用重启后，前端可主动查询 MCP 示例题。每个请求结束后关闭客户端和子进程；初始化与每次工具请求分别设置 5 秒超时。固定示例题库独立于个人上传资料，不参与 RAG 或模型回答评价。没有配置、服务缺失或调用失败时会提示状态，不阻止主应用正常启动。

主应用和服务之间已在本机使用 MCP 2024-11-05 完成协议与浏览器联调；其他 MCP 客户端需要支持该协议版本。
## 资料

- [MCP 2024-11-05 生命周期](https://modelcontextprotocol.io/specification/2024-11-05/basic/lifecycle)
- [MCP 2024-11-05 传输](https://modelcontextprotocol.io/specification/2024-11-05/basic/transports)
- [MCP 2024-11-05 工具](https://modelcontextprotocol.io/specification/2024-11-05/server/tools)
- [MCP Java SDK 官方仓库](https://github.com/modelcontextprotocol/java-sdk)
