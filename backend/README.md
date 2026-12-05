# 面试练习助手 · 后端

一个个人使用的 Java 面试练习工作台后端。上传自己的面试资料后，可以向资料提问，或输入题目与自己的回答，让模型基于检索到的内容给出参考建议。项目是可运行的学习原型，不提供登录、权限隔离或生产级安全保护，默认只监听本机。

## 当前实现

- Spring Boot REST API，保存面试资料、分片和对话记录；前端可以查询历史对话。
- 支持上传 UTF-8 的 `.txt`、`.md`（最大 2 MB）。LangChain4j 递归切分成带重叠的片段。
- 使用关键词及中文双字匹配计算简单重合率，选择前 3 条资料并返回文件名、片段和分数。**这不是向量检索**；分数不是模型置信度，也不能证明答案正确。可选传入 `searchQuery`，只使用题目检索，避免回答和提示文字污染检索。
- 配置模型后，Spring AI 调用兼容 OpenAI Chat Completions 接口的服务：提供检索资料及最近 6 条对话，请模型回答或点评；模型可能出错，引用也需要人工核对。未找到相关片段时，不调用模型。
- 没有配置模型时使用**资料摘录模式**：直接显示检索原文，不生成智能点评。模型调用出错时返回错误，不伪装成成功。
- 可选 Redis 缓存检索结果：10 分钟过期，上传或删除事务提交后通过本进程的版本号切换缓存键。Redis 故障时回源查询。这个简单方案仅适用于单实例，不保证多实例缓存一致性。
- 默认 H2 文件数据库，无需安装数据库即可体验；可通过环境变量切换 MySQL。切换数据库后数据不会自动迁移。
- 可选 MCP 示例：主应用作为客户端启动本机的独立 MCP 子进程，按关键词调用只读示例题工具。固定示例题库与上传的资料库相互独立，不会自动加入模型上下文或参与资料检索。

当前不包括向量数据库、混合检索、PDF 解析、账号系统、联网题库或自动化评分标准。

## 启动

需要 JDK 17 或更高。Windows PowerShell 在本目录运行：

```powershell
.\mvnw.cmd spring-boot:run
```

首次会下载 Maven 和项目依赖。默认地址 `http://127.0.0.1:8080`，H2 数据保存在本目录 `data` 下。修改端口：`$env:PORT='8081'`。前端需相应调整代理地址。

先在页面上传 `examples/Java面试资料.md`，试问“HashMap 是否线程安全？”；也可输入“面试官问题：Redis 缓存和数据库如何保持一致？我的回答：先更新数据库再删除缓存。请点评我的回答。”。未配置模型时只能看到相关资料摘录。

## 在页面配置模型（推荐）

启动前后端后，在左侧选择“模型设置”，填写服务地址、模型名称和 API Key，勾选“启用 AI 模型”并保存。设置保存后立即用于新的练习，不需要每次修改都重启后端。服务地址应填写服务商所需的根地址；本项目会追加 `/v1/chat/completions`。请勿将完整接口路径重复填写。

已保存的密钥不会在页面或设置接口中回显。更新设置时留空会保留已有密钥；更换服务地址时必须重新输入密钥，以免把原密钥发送给其他服务商。“清除页面配置”会删除页面保存的配置并回退到启动时的环境变量配置；若没有启用环境变量模型，则回到资料摘录模式。

默认配置位于当前用户目录 `.interview-lab/model-settings.json`。Windows 使用当前 Windows 用户的 DPAPI 加密密钥，并限制文件权限；其他系统目前依赖用户文件权限保护，密钥未加密。请勿共享配置文件。修改配置后需上传相关资料、提交练习来验证服务；保存成功不代表服务商已验证密钥。题目、回答、部分历史和检索片段会发送给所配置的服务商。

如果前端因为端口占用而运行在其他端口，模型设置的本机来源白名单需要在启动后端前同步配置。例如前端地址是 `http://127.0.0.1:5174`：

```powershell
$env:APP_MODEL_SETTINGS_ALLOWED_ORIGINS='http://127.0.0.1:5174'
.\mvnw.cmd spring-boot:run
```

多个本机来源可用英文逗号分隔。默认允许 `http://127.0.0.1:5173` 和 `http://localhost:5173`；该设置不适用于向公网开放本项目。

## 通过环境变量连接模型（可选）

在启动前设置（仅对当前 PowerShell 窗口有效）：

```powershell
$env:AI_CHAT_MODEL='openai'
$env:OPENAI_API_KEY='你的密钥'
$env:OPENAI_MODEL='gpt-4o-mini'
# 可选：服务商兼容 OpenAI 的根地址，例如 https://api.openai.com；路径是否需要 /v1 取决于服务商。
$env:OPENAI_BASE_URL='https://api.openai.com'
.\mvnw.cmd spring-boot:run
```

请按照具体服务商的接口兼容性、认证与计费要求配置。`OPENAI_BASE_URL` 在本项目 Spring AI 1.0 配置下会由 SDK 追加 `/v1/chat/completions`；不应重复追加路径。不要把密钥提交到仓库。模型可见用户输入、最近 6 条消息及检索出的资料，上传敏感资料前应自行确认模型提供方的数据处理政策。联网模型服务未随项目提供，需要自行准备。

## MySQL 和 Redis（可选）

先创建 MySQL 数据库 `interview_copilot`，启动时自动创建项目所需的数据表：

```powershell
$env:DB_URL='jdbc:mysql://localhost:3306/interview_copilot?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai'
$env:DB_USERNAME='你的用户名'
$env:DB_PASSWORD='你的密码'
$env:REDIS_ENABLED='true'
$env:REDIS_HOST='127.0.0.1'
$env:REDIS_PORT='6379'
$env:REDIS_PASSWORD='你的密码' # 无密码时不设置
.\mvnw.cmd spring-boot:run
```

仅想使用 MySQL 时可不设置 Redis 环境变量。切换数据库建议使用空库；`CREATE TABLE IF NOT EXISTS` 并不负责将旧表迁移为新结构。

## MCP 示例题（可选）

先在 `../interview-mcp-server` 目录运行 `.\mvnw.cmd package` 构建，再在后端目录启动前设置：

```powershell
$env:MCP_ENABLED='true'
$env:MCP_SERVER_JAR=(Resolve-Path '../interview-mcp-server/target/interview-mcp-server-1.0.0.jar').Path
.\mvnw.cmd spring-boot:run
```

主服务会为每次请求启动本地 Java 子进程，并通过标准输入输出执行 MCP 初始化、工具发现及 `list_questions` 调用，支持的协议版本为 `2024-11-05`。接口为 `GET /api/mcp/questions?keyword=Redis`；关闭或异常时返回状态和可读提示。初始化及请求分别设置 5 秒超时，最多并发 2 个子进程。只应把 `MCP_SERVER_JAR` 指向可信任的本地程序；该示例不向模型自动暴露工具，不读取用户上传的文档。

## 核心接口

所有接口位于 `/api`：`GET /health` 查看模式；`GET /dashboard` 查看数量；`GET/POST /documents` 查询和上传资料；`DELETE /documents/{id}` 删除资料及片段；`GET/POST /conversations` 查询及创建练习；`GET /conversations/{id}/messages` 获取历史；`POST /chat` 提交 `{"conversationId":1,"question":"...","searchQuery":"..."}`（`conversationId` 和 `searchQuery` 可省略），返回回答、来源和模式；`GET /mcp/questions` 可选获取 MCP 示例题。错误时一般返回 `{"message":"原因"}`。

## 后端分包

| 包 | 职责 |
| --- | --- |
| `controller` | 接收资料、会话、练习、系统状态、模型设置和 MCP 选题请求 |
| `service / service.impl` | 资料切分、练习流程、检索排序、会话保存和模型设置 |
| `mapper` | 使用 MyBatis 注解 Mapper 查询和写入资料、片段、会话及消息 |
| `pojo` | 请求、响应及业务数据对象 |
| `ai` | 组装面试点评 Prompt，通过 Spring AI 调用模型 |
| `cache` | 读写 Redis 检索缓存，文档变更提交后更新缓存版本 |
| `service.impl.McpQuestionServiceimpl` | 启动本地 MCP 服务，发现并调用示例题工具 |
| `exception` | 将应用异常转换为 HTTP 错误响应 |

读练习链路可以从 `PracticeController.chat()` 进入 `PracticeServiceimpl.review()`，然后分别看 `KnowledgeSearchServiceimpl` 如何检索、`InterviewFeedbackClient` 如何生成反馈，以及 `ConversationServiceimpl` 如何保存本轮对话。

## 验证

```powershell
.\mvnw.cmd test
```

集成测试使用独立内存数据库覆盖上传、关键词检索和摘录、历史保存、删除失效及文件类型校验；另以模拟 ChatModel 验证 Spring AI 调用与引用返回。测试不需要模型、MySQL 或 Redis，不能代替对真实模型和外部服务的联调。
