# Fly AI Agent 全面优化方案

> **状态**：待用户确认（本文档仅分析与建议，不直接开发）
> **撰写时间**：2025-05-02
> **分析范围**：后端 41 个 Java 文件 + 前端 18 个文件 + 配置 + 依赖

---

## 一、项目现状总评

项目已完成两轮重要优化：
- ✅ **路线 B（SSE 协议升级）**：progress / answer / done 三路事件已落地
- ✅ **强化项 D1-D4**：系统提示词中文化、工具返回紧凑 JSON、最终汇总环节、工具失败降级
- ✅ **前端 UI 重设计**：组件抽象（ChatLayout）、markdown-it 渲染、ThinkingPanel 折叠

**整体完成度较高，代码质量不错**。以下是我从「响应速度」「代码质量」「安全健壮性」「扩展性」四个维度深入分析后的优化建议。

---

## 二、响应速度优化（核心痛点）

### 2.1 瓶颈定位

用户提问到看到最终回答的完整链路：

```
用户发问 → think(1次LLM call) → act(工具执行) → think(1次LLM call) → act(工具执行)
         → ... 重复 2~5 轮 ...
         → doTerminate → streamFinalAnswer(再1次LLM call) → 用户看到答案
```

**关键数据**：
- 每次 `think()` = 1 次 LLM 同步请求（`call()`），耗时约 2~8 秒
- 每次 `act()` = 工具网络请求（Tavily 搜索 1~3 秒，网页抓取 2~5 秒）
- 最终 `streamFinalAnswer()` = 再 1 次 LLM 流式请求，首 token 约 1~3 秒
- **总计**：典型 3 轮工具调用 = **6 次 LLM 调用 + 3 次工具网络请求 + 1 次汇总** ≈ **25~50 秒**

### 2.2 优化方案（按收益排序）

#### ⚡ S1. 减少不必要的汇总调用（收益：高，改动：小）

**现状**：`BaseAgent.java:175` — ReAct 循环结束后总是调用 `streamFinalAnswer()`，即便 `think()` 返回 false（LLM 已给出文本回答时）。

**方案**：当 `think()` 返回 false 且 assistantMessage 中已有高质量文本时，直接将该文本作为 answer 流式推送，跳过 summary call。

**预计节省**：1 次 LLM 调用 ≈ 3~8 秒（对简单问题尤为明显）

---

#### ⚡ S2. 并行执行多工具调用（收益：高，改动：中）

**现状**：`ToolCallAgent.java:110` — `toolCallingManager.executeToolCalls()` 是串行执行所有工具。当 LLM 一次请求调用 2~3 个工具时，耗时是累加的。

**方案**：检测到多工具调用时，使用 `CompletableFuture.allOf()` 并行执行，合并结果后写入 messageList。

**预计节省**：多工具场景下 2~6 秒

---

#### ⚡ S3. 精简 NEXT_STEP_PROMPT 减少 token 消耗（收益：中，改动：小）

**现状**：每轮 think 都把 `NEXT_STEP_PROMPT` 作为 UserMessage 追加到 messageList（`ToolCallAgent.java:65`），随着轮次增加，重复的 prompt 文本会累积在上下文中，增加输入 token 数量。

**方案**：
1. 只在首轮追加 NEXT_STEP_PROMPT，后续轮次不再重复追加
2. 或者改为 system 级别提示，避免膨胀 messageList

**预计节省**：每轮减少约 100 token 输入，减少 LLM 推理时间

---

#### ⚡ S4. Tavily 搜索优化（收益：中，改动：小）

**现状**：
- `TavilySearchTool.java:51` — `max_results: 5`，每条结果 snippet 最长 240 字符
- `TavilySearchTool.java:64-66` — 中文查询返回英文时会调用 GoogleTranslate，额外 1~2 秒网络请求
- `search_depth: "basic"` 已是最快档

**方案**：
1. `max_results` 从 5 降为 3（大多数场景 3 条足够，节省输出 token）
2. 移除自动翻译逻辑 —— 查询已加 `" 中文"` 后缀，Tavily 自带 `include_answer: true` 已产出摘要，翻译额外延迟得不偿失
3. snippet 长度从 240 降到 160（LLM 足够理解上下文）

**预计节省**：1~3 秒（翻译 + 减少 token）

---

#### ⚡ S5. 使用自定义线程池替代默认 ForkJoinPool（收益：中，改动：小）

**现状**：`BaseAgent.java:138` — `CompletableFuture.runAsync()` 使用 JDK 默认的 `ForkJoinPool.commonPool()`，线程数 = CPU 核心数 - 1。多用户并发时线程争抢严重。

**方案**：创建专用的 `ExecutorService`（固定 8~16 线程），通过 `runAsync(task, executor)` 使用。

---

#### ⚡ S6. 控制 messageList 上下文膨胀（收益：中，改动：中）

**现状**：工具返回的完整 JSON（如 Tavily 的 5 条搜索结果）全部留在 messageList 中。随着步骤增加，上下文窗口快速膨胀，导致：
- LLM 推理变慢（输入 token 越多越慢）
- 可能超出上下文窗口限制

**方案**：在每轮 act() 结束后，对已消费的工具结果做摘要压缩：
- 保留 `ToolResponseMessage` 的结构（框架需要）
- 将超过 500 字符的 responseData 截断，附注 `(已截断，完整数据已记录)`
- 或引入 sliding window：只保留最近 N 条完整消息，更早的做 summary

---

#### ⚡ S7. WebScrapingTool 添加超时和重试控制（收益：低-中，改动：小）

**现状**：`WebScrapingTool.java:26` — Jsoup 超时 15 秒，无重试。某些网页响应慢会卡住整个 step。

**方案**：
1. 超时从 15 秒降到 8 秒
2. 添加 1 次快速重试（重试间隔 500ms）
3. 对常见的超时/403 错误返回友好 JSON，避免 LLM 反复尝试

---

### 2.3 速度优化汇总表

| 编号 | 优化项 | 改动文件 | 预计节省 | 复杂度 |
|------|--------|----------|----------|--------|
| S1 | 跳过不必要的 summary call | `BaseAgent.java` | 3~8 秒 | ⭐ |
| S2 | 并行工具执行 | `ToolCallAgent.java` | 2~6 秒 | ⭐⭐ |
| S3 | 精简 NEXT_STEP_PROMPT 追加 | `ToolCallAgent.java` | ~1 秒/轮 | ⭐ |
| S4 | Tavily 搜索瘦身 + 去翻译 | `TavilySearchTool.java` | 1~3 秒 | ⭐ |
| S5 | 自定义线程池 | `BaseAgent.java` + 新建 Config | ~0.5 秒 | ⭐ |
| S6 | 上下文膨胀控制 | `ToolCallAgent.java` | 1~3 秒 | ⭐⭐ |
| S7 | WebScraping 超时调优 | `WebScrapingTool.java` | 0~7 秒 | ⭐ |

**乐观估计**：典型场景可从 25~50 秒 → **12~25 秒**，提速约 40~50%。

---

## 三、代码质量优化

### 3.1 后端

#### Q1. `font-asian` 依赖 scope 错误 ❗

**文件**：`pom.xml:148`

```xml
<dependency>
    <groupId>com.itextpdf</groupId>
    <artifactId>font-asian</artifactId>
    <version>9.1.0</version>
    <scope>test</scope>  <!-- ❌ 应该去掉 test scope -->
</dependency>
```

`PDFGenerationTool.java:36` 在运行时使用了 `STSongStd-Light` 中文字体，但 `font-asian` 被标记为 `test` scope，生产环境打包时不会包含该依赖，会导致 PDF 中文字体加载失败。

**修复**：移除 `<scope>test</scope>`。

---

#### Q2. TerminalOperationTool 编码不匹配

**文件**：`TerminalOperationTool.java:32`

```java
new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8)
```

Windows `cmd.exe` 默认使用 GBK（CP936）编码输出。用 UTF-8 读取会导致中文输出乱码。

**修复**：改为 `Charset.forName("GBK")` 或使用 `ProcessBuilder` 设置 `environment().put("CHCP", "65001")` 强制 UTF-8。

---

#### Q3. NEXT_STEP_PROMPT 重复追加导致上下文污染

**文件**：`ToolCallAgent.java:64-66`

```java
if (StrUtil.isNotBlank(getNextStepPrompt())) {
    getMessageList().add(new UserMessage(getNextStepPrompt()));
}
```

每轮 think 都追加一条相同的 UserMessage。5 轮后 messageList 里有 5 条一模一样的提示词，浪费 token 且干扰 LLM 理解。

**修复**：改为只在第 1 轮追加，或 think 开头先删除上一轮的 NEXT_STEP_PROMPT 再追加新的。

---

#### Q4. `chatWithManusSse` 旧端点未传 chatId

**文件**：`AiController.java:97`

```java
public SseEmitter doChatWithManus(String message) {
    YuManus yuManus = new YuManus(allTools, dashscopeChatModel, toolCallbackProvider);
    return yuManus.runStream(message);
}
```

旧端点没有 `chatId` 参数，也没有标记 `@Deprecated`。前端 `request.js` 仍导出 `chatWithManusSse`（旧版函数）。

**建议**：要么标记 `@Deprecated` 并添加注释引导使用新端点，要么直接删除旧端点和前端对应函数。

---

#### Q5. LoveApp 构造器硬编码路径

**文件**：`LoveApp.java:48`

```java
String fileDir = System.getProperty("user.dir") + "/tmp/chat-memory";
```

路径硬编码，不可配置。应提取到 `application.yml` 中，通过 `@Value` 注入。

---

#### Q6. MyLoggerAdvisor 流式场景下 NPE 风险

**文件**：`MyLoggerAdvisor.java:32`

```java
log.info("AI Response: {}", advisedResponse.response().getResult().getOutput().getText());
```

流式场景中 `response().getResult()` 可能为 null（中间帧），未做空安全检查。

---

### 3.2 前端

#### Q7. `cleanAgentTrace` 正则可能已过时

**文件**：`MessageContent.vue:87-102`

这些正则是为旧版 SSE 协议设计的（当时 Step 文本直接推给前端）。新协议下 answer 通道只推最终答，progress 单独渲染，这些正则理论上不再需要。

**建议**：保留但添加注释标记为 legacy，或在确认新协议完全覆盖后移除。

---

#### Q8. localStorage 无容量管理

**文件**：`useChatSessions.js`

localStorage 大小限制约 5~10MB。大量长对话可能超限，导致 `setItem` 抛异常。

**建议**：
1. `persistCurrent` 加 try/catch
2. 会话数 > 50 时自动清理最早的会话
3. 单条消息 text 过长时截断存储

---

#### Q9. 旧版 `chatWithManusSse` 函数可清理

**文件**：`request.js:50-70`

`chatWithManusSse` 调用旧端点 `/ai/manus/chat`，前端已全面切换到 `chatWithManusFluxSse`。该函数可删除以减少混淆。

---

## 四、安全与健壮性

### 4.1 高优先级

#### R1. TerminalOperationTool 安全风险 ⚠️

**文件**：`TerminalOperationTool.java:25`

允许 LLM 执行任意 Windows shell 命令，无白名单、无沙箱。

**建议**：
1. 添加命令白名单（仅允许 `dir`, `type`, `echo`, `ping` 等安全命令）
2. 禁止包含 `del`, `rm`, `format`, `shutdown`, `net`, `reg`, `powershell` 等关键词的命令
3. 设置执行超时（当前 `process.waitFor()` 无超时，可能永久阻塞）

---

#### R2. CORS 配置过于宽松

**文件**：`CorsConfig.java:20`

```java
.allowedOriginPatterns("*")
```

**建议**：限制为 `http://localhost:3000` 和部署域名。

---

#### R3. API 无任何鉴权

所有接口裸露，任何人可直接调用。短期至少应添加简单的 API Key 校验或限流。

---

### 4.2 中优先级

#### R4. 错误信息可能泄露内部细节

**文件**：多处工具的 `catch` 块返回 `e.getMessage()`。

如 `TavilySearchTool.java:87`：
```java
.set("error", "search_failed: " + e.getMessage())
```

生产环境可能暴露内部 API key、文件路径等。

**建议**：工具层面只返回通用错误描述，详细信息只打 log。

---

#### R5. `process.waitFor()` 无超时

**文件**：`TerminalOperationTool.java:38`

```java
exitCode = process.waitFor();
```

无超时参数，恶意或失控命令可永久阻塞线程。

**修复**：`process.waitFor(30, TimeUnit.SECONDS)` + 超时后 `process.destroyForcibly()`。

---

## 五、扩展性建议

### E1. Manus Agent 会话记忆

**现状**：每次请求 `new YuManus(...)`，无会话记忆。用户多轮提问间完全失忆。

**建议**：引入 chatId → YuManus 实例缓存（如 `ConcurrentHashMap<String, YuManus>` + TTL 淘汰），或将 messageList 持久化。

---

### E2. 可配置的模型参数

**现状**：模型选择和参数（temperature、top_p、max_tokens）全部硬编码。

**建议**：在 `application-local.yml` 中暴露关键参数，支持运行时调整。对 Agent 场景，think 步骤可用更低 temperature（更确定），summary 步骤可用稍高 temperature（更流畅）。

---

### E3. 工具执行超时统一管理

**现状**：各工具超时各自为政（Jsoup 15s，HttpUtil 默认无限）。

**建议**：在 `ToolCallAgent.act()` 外层包一个统一的 `CompletableFuture.get(timeout)` 保护层。

---

### E4. Token 用量统计

**现状**：无任何 token 使用量统计。

**建议**：在 `MyLoggerAdvisor` 中记录每次调用的 input/output token 数，累加后定期打印或暴露为 Actuator 指标。有助于监控成本和发现上下文膨胀问题。

---

## 六、优先级排序与建议执行计划

### 第一优先级：提升响应速度（用户核心诉求）

| 顺序 | 编号 | 改动 | 预计耗时 |
|------|------|------|----------|
| 1 | S1 | 跳过不必要的 summary call | 20 min |
| 2 | S3 | 修复 NEXT_STEP_PROMPT 重复追加 | 15 min |
| 3 | S4 | Tavily 搜索瘦身 + 去翻译 | 15 min |
| 4 | S7 | WebScraping 超时调优 | 10 min |
| 5 | S2 | 并行工具执行 | 40 min |
| 6 | S6 | 上下文膨胀控制 | 30 min |
| 7 | S5 | 自定义线程池 | 20 min |

**小计**：约 2.5 小时

### 第二优先级：修复已知 Bug

| 顺序 | 编号 | 改动 | 预计耗时 |
|------|------|------|----------|
| 1 | Q1 | 修复 font-asian scope | 2 min |
| 2 | Q2 | 修复 TerminalOp 编码 | 5 min |
| 3 | Q3 | 同 S3 已修 | 0 min |
| 4 | R5 | process.waitFor 超时 | 5 min |

**小计**：约 15 分钟

### 第三优先级：安全加固

| 顺序 | 编号 | 改动 | 预计耗时 |
|------|------|------|----------|
| 1 | R1 | TerminalOp 命令白名单 | 20 min |
| 2 | R4 | 工具错误信息脱敏 | 15 min |
| 3 | R2 | CORS 收紧 | 5 min |

**小计**：约 40 分钟

### 第四优先级：代码清理 & 扩展

| 顺序 | 编号 | 改动 | 预计耗时 |
|------|------|------|----------|
| 1 | Q4 | 清理旧端点 | 10 min |
| 2 | Q5 | LoveApp 路径可配置 | 10 min |
| 3 | Q9 | 清理前端旧函数 | 5 min |
| 4 | Q8 | localStorage 容量管理 | 15 min |
| 5 | E1 | Manus 会话记忆 | 60 min |
| 6 | E4 | Token 统计 | 30 min |

**小计**：约 2 小时

---

## 七、需要你确认的事项

### Q1：速度优化范围
- [ ] **A1**. 全部执行 S1~S7（推荐，约 2.5 小时）
- [ ] **A2**. 只做低风险项 S1 + S3 + S4 + S7（约 1 小时，立竿见影）
- [ ] **A3**. 自选组合

### Q2：是否修复已知 Bug（Q1-Q3, R5）
- [ ] **B1**. 全修（推荐，仅 15 分钟）
- [ ] **B2**. 暂不动

### Q3：安全加固
- [ ] **C1**. 做 R1（TerminalOp 白名单，最重要）
- [ ] **C2**. 全做 R1 + R2 + R4
- [ ] **C3**. 暂不做

### Q4：是否做 Manus 会话记忆（E1）
- [ ] **D1**. 做（让用户多轮对话不失忆，体验提升大）
- [ ] **D2**. 暂不做

### Q5：其他你想改/不想动的地方？
> ____（自由补充）

---

**确认后我逐步实施，每完成一个优先级提交一次代码供你检查。**
