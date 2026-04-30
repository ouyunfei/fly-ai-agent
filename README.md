# AI 心语助手

> 仓库目录名：`fly-ai-agent`

`AI 心语助手` 是一个面向情感陪伴与恋爱咨询场景的 AI 应用项目，基于 `Spring Boot + Spring AI + Vue3` 构建。  
项目的目标不是做一个普通的“聊天机器人”，而是把用户的模糊情绪诉求，转化为 `可记忆、可检索、可推理、可执行` 的解决方案。

它围绕“陪伴、开导、建议、规划”四个方向展开，支持：

- 多轮情感对话
- 会话记忆与上下文延续
- 基于恋爱知识库的 RAG 检索增强
- Tool Calling 工具调用
- MCP 外部能力扩展
- SSE 流式输出
- 情感建议、文案生成、报告/PDF 输出

## 项目定位

一句话概括：

> AI 心语助手 = 情感陪伴对话 + 恋爱知识检索 + 智能行动规划

和常规“调用大模型接口返回一句话”的 Demo 不同，这个项目更偏 AI 应用工程化实践，重点解决：

- 如何让 AI 记住用户上下文
- 如何让 AI 基于知识库给出更稳定的建议
- 如何让 AI 具备执行能力，而不只是回答能力
- 如何把流式响应、会话管理、外部工具、MCP 能力串起来

## 核心能力

### 1. 情感陪伴对话

- 预置恋爱心理顾问系统提示词
- 聚焦单身、恋爱、已婚三类情感场景
- 引导用户表达问题背景、过程、情绪与诉求
- 输出更偏“安抚 + 分析 + 建议”的回答风格

### 2. 多轮记忆

- 基于 `ChatMemory` 保存历史消息
- 通过 `chatId` 维持同一会话上下文
- 当前实现支持文件持久化记忆
- 为后续扩展到 `MySQL / Redis / Kryo` 持久化方案预留空间

### 3. 恋爱知识库 RAG

- 知识来源于本地 Markdown 文档
- 当前内置三类知识：
  - 单身篇
  - 恋爱篇
  - 已婚篇
- 支持 `SimpleVectorStore` 和 `PGVector`
- 支持：
  - 查询重写 `QueryRewriter`
  - 关键词元信息增强 `KeywordMetadataEnricher`
  - 空上下文兜底，避免模型脱离领域乱答

### 4. 工具调用能力

为了让 AI 从“只会说”变成“能帮用户完成事情”，项目内置了多种工具：

- `FileOperationTool`：读写文件
- `WebScrapingTool`：抓取网页内容
- `ResourceDownloadTool`：下载资源
- `TerminalOperationTool`：执行终端命令
- `PDFGenerationTool`：生成 PDF
- `TavilySearchTool`：联网搜索
- `GoogleTranslateTool`：翻译
- `TerminateTool`：终止 Agent 执行

这些能力让 AI 心语助手不仅能给建议，还能进一步完成：

- 生成情感建议文档
- 输出恋爱计划 PDF
- 搜索约会地点或参考信息
- 下载素材或整理内容

### 5. MCP 扩展能力

项目包含一个独立子模块 `yu-image-search-mcp-server`，通过 MCP 协议提供图片搜索能力。

当前可以用于：

- 搜索情感文案配图
- 搜索约会灵感图片
- 为后续图文混合建议、海报生成、约会方案展示做准备

### 6. 通用智能体能力

除了垂直场景应用 `LoveApp` 外，项目还实现了一个实验性通用 Agent：`YuManus`。

它基于：

- `BaseAgent`
- `ReActAgent`
- `ToolCallAgent`

形成 `think -> act` 的多步推理闭环，可用于验证：

- 多工具协同
- 自主决策
- 任务分步骤执行
- SSE 逐步输出执行过程

在 AI 心语助手项目中，这部分更像底层智能行动引擎，而不是首页主角。

## 技术亮点

- 基于 `Spring AI` 构建情感场景应用，而不是简单封装模型接口
- 将 `多轮记忆 + RAG + Tool Calling + MCP` 串成完整链路
- 自定义 `Advisor` 体系，实现日志、权限、敏感词、Prompt 增强
- 使用 `PGVector` 构建向量检索能力
- 后端支持 `Flux<String>`、`ServerSentEvent`、`SseEmitter` 三类流式响应
- 前端支持会话列表、本地持久化、打字机效果、停止生成

## 技术栈

### 后端

- Java 21
- Spring Boot 3.5
- Spring AI 1.0.0-M6
- Spring AI Alibaba / DashScope
- PostgreSQL + PGVector
- Hutool
- Jsoup
- iText PDF
- Knife4j / OpenAPI

### 前端

- Vue 3
- Vue Router
- Axios
- Vite

### 扩展服务

- Spring AI MCP Server
- Pexels 图片搜索 API

## 项目结构

```text
fly-ai-agent
├─ src/main/java/com/fly/flyagent
│  ├─ advisor        # 日志、安全、敏感词、Prompt 增强
│  ├─ agent          # Agent 抽象与 YuManus 实现
│  ├─ app            # AI 心语助手核心应用（LoveApp）
│  ├─ chatmemory     # 会话记忆实现
│  ├─ config         # 配置类
│  ├─ controller     # 接口层
│  ├─ rag            # RAG 配置与增强逻辑
│  └─ tools          # 工具调用能力
├─ src/main/resources
│  ├─ application.yml
│  ├─ mcp-servers.json
│  └─ document       # 恋爱知识库 Markdown 文档
├─ fly-ai-agent-frontend
│  └─ src            # Vue3 前端
└─ yu-image-search-mcp-server
   └─ src            # MCP 图片搜索服务
```

## 运行环境

建议环境：

- JDK 21
- Maven 3.9+
- Node.js 18+
- PostgreSQL 14+，并安装 `pgvector` 扩展

## 配置说明

主项目默认激活 `local` 配置：

```yaml
spring:
  profiles:
    active: local
```

由于 `application-local.yml` 已被忽略，请自行创建：

`src/main/resources/application-local.yml`

示例配置：

```yaml
spring:
  ai:
    dashscope:
      api-key: your-dashscope-api-key
      chat:
        options:
          model: qwen-plus
  datasource:
    url: jdbc:postgresql://localhost:5432/your_db
    username: your_username
    password: your_password

search-api:
  api-key: your-search-api-key

tavily-api:
  api-key: your-tavily-api-key
```

如果你需要启用 `PGVector`，请提前在 PostgreSQL 中安装向量扩展。

## 启动方式

### 1. 启动 MCP 图片搜索服务

进入子模块：

```bash
cd yu-image-search-mcp-server
```

Windows：

```bash
mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=sse
```

macOS / Linux：

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=sse
```

默认端口：

- `8127`

### 2. 启动后端服务

在根目录执行：

```bash
mvn spring-boot:run
```

默认端口：

- `8123`
- Context Path：`/api`

Swagger / Knife4j：

- `http://localhost:8123/api/swagger-ui.html`

### 3. 启动前端

进入前端目录：

```bash
cd fly-ai-agent-frontend
```

安装依赖：

```bash
npm install
```

启动开发环境：

```bash
npm run dev
```

默认地址：

- `http://localhost:3000`

前端通过 Vite 代理将 `/api` 转发到后端 `8123`。

## 主要接口

### AI 心语助手对话

- `GET /api/ai/love_app/chat/sync`
  - 同步情感对话
- `GET /api/ai/love_app/chat/sse`
  - `Flux<String>` 流式输出
- `GET /api/ai/love_app/chat/server_sent_event`
  - `ServerSentEvent<String>` 输出
- `GET /api/ai/love_app/chat/sse_emitter`
  - `SseEmitter` 输出

### 通用 Agent 实验接口

- `GET /api/ai/manus/chat`
  - 通用 Agent 流式执行

### 健康检查

- `GET /api/health`

## 前端页面

- `/`：应用首页
- `/love-app`：AI 心语助手主对话页
- `/manus`：通用智能体实验页

前端支持：

- 流式消息展示
- 会话本地持久化
- 历史会话切换
- 停止生成
- 打字机效果

## 测试覆盖

当前测试主要覆盖：

- `LoveApp` 对话与工具调用
- `YuManus` Agent 运行
- `Advisor` 行为验证
- 工具类能力测试
- `PGVector` 基础检索测试
- MCP 图片搜索测试

运行测试：

```bash
mvn test
```

## 开发说明

### 关于 MCP 连接方式

当前默认启用 `SSE` 连接：

```yaml
spring:
  ai:
    mcp:
      client:
        sse:
          connections:
            server1:
              url: http://localhost:8127
```

如果你想切换为 `stdio` 模式，可以参考：

- `src/main/resources/mcp-servers.json`

### 关于 Ollama

`src/main/resources/application.yml` 中预留了 Ollama 配置示例，目前处于注释状态。  
如果你希望替换为本地模型，可在当前工程基础上继续适配。

## 注意事项

- 请不要把真实的 API Key、数据库密码提交到仓库。
- `TerminalOperationTool`、文件读写、资源下载等能力在生产环境应加白名单和权限控制。
- `PGVector` 启动装载知识库时，生产环境建议补充幂等与去重逻辑。
- `mcp-servers.json` 中如果包含演示密钥，请在真实使用前替换。

## 后续优化方向

- 会话记忆升级：摘要记忆、冷热分层、数据库持久化
- RAG 优化：更细粒度切分、召回评估、过滤增强
- Agent 优化：失败重试、任务恢复、多工具规划优化
- 安全治理：密钥托管、工具审计、命令隔离
- 可观测性：链路追踪、Token 统计、工具调用监控

## 项目总结

AI 心语助手的核心价值，不是“让模型回复一句话”，而是：

> 让 AI 在情感陪伴场景中，既能理解用户情绪，又能基于知识、上下文和工具能力，给出更稳定、更可执行的帮助。

如果你也在做 AI 应用开发，这个项目可以作为一个从“聊天 Demo”走向“场景化 AI 应用”的实践参考。
