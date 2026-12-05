# 面试研习室 Interview Lab

一个面向个人日常使用的面试练习项目：上传学习笔记，填写面试题和自己的回答，查看资料摘录或模型反馈，并保存练习记录。支持在页面配置兼容 OpenAI Chat Completions 的模型服务。

## 功能

- **面试资料**：上传 UTF-8 编码的 `.txt`、`.md`（单文件不超过 2 MB），查看和删除资料。
- **面试练习**：填写题目和回答，基于资料展示检索结果；启用模型后，可对回答生成参考反馈。
- **参考依据与记录**：查看本次检索到的资料片段，重新打开历史练习。
- **模型设置**：在网页配置服务地址、模型名称和 API Key；保存后用于后续练习，已保存的密钥不会回显。
- **MCP 示例题**：可选启动本地 MCP 只读服务，按关键词查询 5 道固定示例题并填入练习页面。

## 前后端联调

浏览器上传示例 Markdown，随后从独立 MCP 服务查询 Redis 面试题。提交回答后，页面显示点评、引用的资料片段和已保存的练习记录。截图中的点评由本地模拟模型返回。

### 模拟面试与参考资料

![提交 Redis 面试练习后显示点评、历史记录和引用资料](docs/images/practice-review.png)

### MCP 示例题查询

![通过独立 MCP 服务查询 Redis 示例面试题](docs/images/mcp-question-picker.png)

## 项目结构

```text
frontend/              Vue 3 + Vite 前端
backend/               Spring Boot、MyBatis、Spring AI 和 LangChain4j 后端
interview-mcp-server/  本地 MCP stdio 示例题服务
```

默认使用 H2 文件数据库和资料摘录模式，无需 MySQL、Redis 或模型 API Key 即可体验。后端只监听本机，是个人学习原型，没有账号与多用户权限隔离。

## 环境

- JDK 17 或更高版本。
- Node.js 20 或更高版本，以及 npm。
- 首次运行 Maven Wrapper 与 npm 安装依赖时需要联网。

## 快速启动

在仓库根目录打开两个终端，分别执行：

**后端：**

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

macOS / Linux 使用 `cd backend && ./mvnw spring-boot:run`。后端默认监听 `127.0.0.1:8080`，H2 数据默认保存在后端启动工作目录的 `data/` 中。

**前端：**

```powershell
cd frontend
npm install
npm run dev
```

访问终端给出的地址，默认是 `http://127.0.0.1:5173`。前端开发服务器将 `/api` 请求代理到本机 8080。若前端切换到其他端口，需要按 [后端说明](backend/README.md)设置本机来源白名单。

进入“面试资料”，上传 [Java 面试示例资料](backend/examples/Java面试资料.md)，然后在“模拟面试”中填写问题和回答并提交。默认模式返回相关资料摘录，**不提供 AI 点评**。

## 配置模型

在页面的“模型设置”中填写兼容 OpenAI Chat Completions 的服务地址、模型名称和 API Key，启用后保存。保存后对后续练习生效；保存成功不代表已验证密钥，需要先上传相关资料并提交练习。项目会在服务地址后追加 `/v1/chat/completions`；请根据服务商接口文档填写根地址或必要的路径前缀。

Windows 上，密钥由当前用户的 DPAPI 加密并保存于用户目录的 `.interview-lab/model-settings.json`；其他系统当前仅依靠文件权限保护，密钥未加密。题目、回答、部分历史记录和检索到的资料会发送给所选服务商。更换服务地址需重新输入密钥；清除页面配置后会回退到环境变量配置。

## 使用 MCP 示例题

先构建独立服务：

```powershell
cd interview-mcp-server
.\mvnw.cmd package
```

macOS / Linux 使用 `./mvnw package`。然后在**后端目录**启动前设置环境变量：

```powershell
cd ../backend
$env:MCP_ENABLED = 'true'
.\mvnw.cmd spring-boot:run
```

macOS / Linux 使用 `cd ../backend && MCP_ENABLED=true ./mvnw spring-boot:run`。后端默认查找 `../interview-mcp-server/target/interview-mcp-server-1.0.0.jar`；如改变目录或从其他工作目录启动，请通过 `MCP_SERVER_JAR` 指向可信任的服务 jar。启用后点击页面“从 MCP 题库选题”查询。

## 范围与限制

- 资料检索使用关键词和中文双字重合率，并非向量检索或混合检索；引用是检索依据，不保证模型的每个结论都正确。
- 上传仅支持 TXT / Markdown，不支持 PDF；未检索到相关资料时不会调用模型。
- MCP 固定题库与上传的资料相互独立，不会自动加入模型上下文。
- 可选 MySQL 与 Redis 配置见 [后端说明](backend/README.md)。Redis 缓存实现面向单实例，不保证多实例一致性。
- 模型服务需自行配置；网络、密钥、模型名称和接口兼容性取决于服务商。

## 测试

```powershell
cd backend
.\mvnw.cmd test
```

`frontend` 目录可执行 `npm run build`；MCP 的构建和协议验证详见 [MCP 服务说明](interview-mcp-server/README.md)。测试中的模型服务使用本地模拟，不等同于对真实服务商的验证。

参考资料：[Spring AI RAG 文档](https://docs.spring.io/spring-ai/reference/1.0/api/retrieval-augmented-generation.html)、[LangChain4j RAG 文档](https://docs.langchain4j.dev/tutorials/rag/)、[MCP 工具规范](https://modelcontextprotocol.io/specification/2024-11-05/server/tools)。
