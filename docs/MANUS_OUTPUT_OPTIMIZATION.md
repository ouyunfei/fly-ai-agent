# Manus 输出格式优化方案

> 目标：让 AI 超级智能体的输出从"工具原始痕迹"变成 Gemini / Claude / DeepSeek-R1 那样的精炼、结构化 Markdown。
>
> 状态：**待用户确认**（本文档仅作分析与方案，未开发任何代码）。

---

## 1. 问题对照

### 1.1 当前输出（图 1，问题状态）

```
Title: 成都旅游美食攻略!除了火锅,还有哪些地道小吃?...
Content: 而成都,作为四川的心脏,更是将这份"安逸"刻进骨子里...
URL: https://www.sohu.com/a/1016072052_122605539

Title: 2026 成都前十热门美食之旅
Content: 成都的蜀宴赋提供真正独特的文化餐饮体验...
URL: https://www.klook.com/zh-CN/...

...

File written successfully to: e:/JAVASE/project/fly-ai-agent/tmp/file/chengdu_travel_plan.txt
```

**用户感知**：

- 像看搜索引擎裸响应，而不是「AI 助手回答」
- 暴露内部 URL 列表、文件路径等技术细节
- 没有结构、没有表格、没有摘要、没有要点

### 1.2 期望输出（图 2，Gemini 标准）

- 开头一句话总览
- 多级标题 + emoji 引导段落
- 表格组织对比类信息（预算、必吃清单）
- 完全隐藏 URL / 文件路径 / 工具痕迹
- 一份完整连贯的最终答，而不是多次工具结果的拼贴

### 1.3 关键差异表

| 维度 | 图 1（现状） | 图 2（目标） |
|------|------------|------------|
| 结构 | 平铺 Title/Content/URL | 多级标题 + 列表 + 表格 |
| 摘要 | 无 | 开头一句话总览 |
| 视觉 | 纯文字堆砌 | emoji 引导段落 |
| 隐私 | 暴露源 URL/文件路径 | 全部隐藏 |
| 工具痕迹 | 直接见到 `File written successfully to: ...` | 完全不可见 |
| 数据组织 | 无对比 | 用表格组织对比类信息 |
| 一致性 | 多次工具调用结果拼贴 | 一份完整连贯回答 |

---

## 2. 根因定位（精确到文件:行号）

### 2.1 后端把"中间过程"全部当成最终输出推送给前端

**文件**：`src/main/java/com/fly/flyagent/agent/BaseAgent.java`，第 128 ~ 138 行

```java
for (int i = 0; i < maxSteps && state != AgentState.FINISHED; i++) {
    int stepNumber = i + 1;
    currentStep = stepNumber;
    String stepResult = step();
    String result = "Step " + stepNumber + ": " + stepResult;
    results.add(result);
    sseEmitter.send(result);  // ← 每一步的中间结果都直接推给前端
}
```

**这是问题的总开关**。每个 ReAct 步骤（一次 think + 一次 act）的拼接字符串都被原样塞进 SSE 流，前端因此看到 5 ~ N 段 `Step N: ...`。

### 2.2 工具结果原样回传

**文件**：`src/main/java/com/fly/flyagent/agent/ToolCallAgent.java`，第 130 ~ 134 行

```java
String results = toolResponseMessage.getResponses().stream()
    .map(response -> "工具 " + response.name() + " 返回的结果：" + response.responseData())
    .collect(Collectors.joining("\n"));
return results;  // ← 直接作为 step 的返回值流出
```

`response.responseData()` 是工具的原始返回字符串。

### 2.3 工具自身格式过于"机械"

**文件**：`src/main/java/com/fly/flyagent/tools/TavilySearchTool.java`，第 58 ~ 71 行

```java
return "Title: " + title + "\nContent: " + content + "\nURL: " + url;
// ↑ 图 1 那段就是它产生的
```

**文件**：`src/main/java/com/fly/flyagent/tools/FileOperationTool.java`，第 35 行

```java
return "File written successfully to: " + filePath;
// ↑ 图 1 末尾那段就是它产生的
```

工具返回字符串本来只是给 LLM 当作"观察"的内部数据，不应该出现在最终用户视野。但当前架构等于把 LLM 的私有上下文当成用户对话内容输出。

### 2.4 系统提示词没有约束"输出风格"

**文件**：`src/main/java/com/fly/flyagent/agent/YuManus.java`，第 15 ~ 26 行

- 通篇英文，模型可能用英文格式继续输出
- 没有"使用 Markdown 表格""不暴露 URL""开头给一句话总览"等格式约束
- `NEXT_STEP_PROMPT` 显式要求 "After using each tool, clearly explain the execution results"，等于**反向鼓励**产生图 1 那种内容

### 2.5 没有"最终汇总"环节

ReAct 循环靠模型主动调用 `terminate` 工具结束，**之后就直接退出循环了**，从来没让模型基于所有 tool result 生成一份完整答案。

### 2.6 前端把 SSE chunk 当成原始消息直接拼接渲染

**文件**：`fly-ai-agent-frontend/src/composables/useSseChat.js`

每条 SSE event 都被 append 到 AI 消息文本，markdown-it 一次性渲染。结果就是图 1 那样多段平铺的 `Title:/Content:/URL:` 全部进入气泡。

---

## 3. 优化路线对比

### 路线 A — 极简版（只改后端，只输出最终答）

**思路**：思考-行动循环全部静默执行，只在最后让 LLM 流式生成一份 Markdown 答复。

**改动点**：

1. `BaseAgent.runStream` 移除每步 `sseEmitter.send(result)`
2. 循环结束后追加一次 "summary call"，把累积的 messageList（包含所有工具结果）交给 LLM
3. summary call 改用流式 API（`prompt().stream()`），逐 token 推给前端

**优点**：

- 改动最小（2 个文件）
- 用户感知与图 2 一致
- 前端无需改动

**缺点**：

- 长任务（20 ~ 60s）中间会黑屏，无任何反馈
- 工具失败时也无可见反馈

---

### 路线 B — 推荐版（思考过程折叠 + 最终答展开）

**思路**：借鉴 ChatGPT-o1 / DeepSeek-R1 的"思考链"折叠样式。用户默认看到简洁的最终答，点击"思考过程"展开看 progress / tool 调用详情。

**SSE 协议升级**（区分两类 event）：

```
event: progress
data: 正在搜索成都美食...

event: progress
data: 正在生成行程文件...

event: answer
data: 成都因其悠闲

event: answer
data: 生活与丰富美食

event: done
data:
```

**后端**：

1. `BaseAgent.runStream` 每步发一条**简短的状态文本**（progress 类型），如：
   - "正在思考..."
   - "正在搜索: 成都美食"
   - "正在写入行程文件..."
2. 不再发原始工具返回
3. 循环结束后流式推送最终答（answer 类型）

**前端**：

- `ChatMessage.vue` 中 AI 气泡分两块：
  - 顶部一个 `思考过程 ▼` 轻量折叠条（默认收起），展开后是 progress 列表 —— 类似图 2 上方那个 `Google Search ✓` 区
  - 主体是 answer 流式渲染区，markdown 实时呈现

**优点**：

- 既有"图 2 一样的干净最终答"，又保留可观测性
- 长任务有进度反馈，不黑屏
- 工具失败时 progress 通道能看到错误

**缺点**：

- 前后端 SSE 协议都要改
- 工作量比路线 A 多约 30%

---

### 路线 C — 完整版（工具调用气泡）

**思路**：像 Cursor / Claude 那样，每个工具调用单独成卡片（如 `🔍 Google Search ▼`），点击展开看调用参数和结果。

**SSE 协议**：4 类 event — `tool_start` / `tool_end` / `assistant_text` / `done`。

**优点**：最专业，信息粒度最细。

**缺点**：

- 工作量是路线 B 的 2 ~ 3 倍
- 需要为每种工具做不同的卡片视觉（搜索卡 / 文件卡 / 浏览卡 / 终端卡）
- 教学/演示项目性价比不高

---

## 4. 推荐方案：路线 B + 通用强化项 D

### 4.1 我的推荐结论

**选路线 B**，原因：

- 路线 A 长任务黑屏体验差，用户体验下降
- 路线 C 投入产出比低，对当前项目阶段过度
- 路线 B 完美对齐图 2 视觉，又保留可观测性

不论选哪条路线，以下"通用强化项 D" 都建议同步做（成本极低，收益高）：

### 4.2 通用强化项 D（无论选 A/B/C 都建议做）

#### D1. 重写 SystemPrompt（中文 + 输出规范）

新版 system prompt（中文，强约束输出风格）：

```
你是「云手」(YuManus)，一个能调用工具完成复杂任务的中文 AI 助手。

【输出规范】(必须严格遵守)
1. 始终使用简体中文回答。
2. 用 Markdown 组织答案：使用二级标题、表格、有序/无序列表。
3. 开头给出一句话总览或核心结论 (20~60 字)。
4. 涉及对比类信息 (预算、行程、清单) 优先使用表格。
5. 重要数字/名词加粗，辅以 emoji 引导段落，但不滥用。
6. 绝对不要输出：原始 URL 列表、API 响应字段名 (Title/Content/URL)、
   文件路径、工具名称、Step 编号等技术细节。
7. 信息有冲突时，标注"以最新公开信息为准"。
8. 不确定时坦诚说明，不要编造。

【工具使用】
- 工具结果是给你内部参考的，不要原文复制到最终答中。
- 完成所有信息收集后，调用 terminate 工具结束并给出总结。
```

#### D2. 工具内部输出 JSON 而非"格式化字符串"

把 `TavilySearchTool` / `FileOperationTool` 等工具改为返回紧凑 JSON：

```json
{"results": [{"title": "...", "snippet": "...", "url": "..."}], "answer": "..."}
```

LLM 解析 JSON 比解析 `Title:/Content:/URL:` 更鲁棒，也不会"懒得改写"直接复制粘贴。

#### D3. 新增"最终汇总"步骤

在 ReAct 循环结束后，无论是否调用 terminate，都加一次：

```
基于以上所有信息，按【输出规范】给用户一份完整、精炼、结构化的 Markdown 答复。
```

让 LLM 流式生成最终答。

#### D4. 工具失败友好降级

工具异常不再返回 `Error xxx: yyy`，而是抛业务异常被 agent 捕获，转成 progress 中的友好提示，避免错误信息污染最终答。

---

## 5. 实施清单（基于路线 B + D 估算）

### 5.1 后端改动

| 序号 | 文件 | 改动 | 估时 |
|------|------|------|------|
| 1 | `agent/YuManus.java` | 重写 system / next_step / summary prompt（中文，含输出规范） | 15 min |
| 2 | `agent/BaseAgent.java` | 区分 progress / answer 两路 SSE；增加 streamFinalAnswer 方法 | 40 min |
| 3 | `agent/ToolCallAgent.java` | think/act 不再返回原始结果，转为返回简短 progress 文本 | 20 min |
| 4 | `tools/TavilySearchTool.java` | 返回紧凑 JSON | 15 min |
| 5 | `tools/FileOperationTool.java` | 写入成功只返回 `{"ok":true}`，不暴露路径 | 10 min |
| 6 | `tools/WebScrapingTool.java` 等 | 同步改为 JSON 输出 | 15 min |
| 7 | `controller/AiController.java` | `/manus/chat` 增加 chatId 参数（与 LoveApp 对齐，便于会话） | 10 min |

**后端合计**：约 2 ~ 2.5 小时。

### 5.2 前端改动

| 序号 | 文件 | 改动 | 估时 |
|------|------|------|------|
| 1 | `composables/useSseChat.js` | 解析 SSE event 类型，分发 progress / answer | 30 min |
| 2 | `components/ChatMessage.vue` | AI 气泡新增 `<ThinkingPanel>` 折叠区 | 30 min |
| 3 | `components/ThinkingPanel.vue` | 新建，折叠/展开 + progress 列表 + 状态 spinner | 40 min |
| 4 | `components/MessageContent.vue` | 已经支持 markdown，无需改 | 0 |
| 5 | `composables/useChatSessions.js` | 持久化时同时存 progress 列表 | 15 min |

**前端合计**：约 2 小时。

### 5.3 总工作量

约 **4.5 小时** 一次性投入。

---

## 6. 风险与回滚

| 风险 | 概率 | 影响 | 缓解 |
|------|------|------|------|
| 改动破坏现有 LoveApp 流式聊天 | 低 | 中 | LoveApp 走另一路 endpoint，不受影响 |
| Spring AI 流式 API 在工具调用场景下兼容问题 | 中 | 中 | 先做最小 spike 验证；保留旧 runStream 方法作 fallback |
| Prompt 改成中文后模型输出质量回退 | 低 | 低 | 保留旧版 prompt 作 A/B 对照参数 |
| SSE 协议升级影响第三方接入 | 极低 | 低 | 当前只有自家前端调用 |

**回滚策略**：所有改动通过 Git 提交分阶段进行，每个阶段独立可回滚。

---

## 7. 验收标准

完成后必须满足：

1. 输入"帮我规划一份 5 天 4 晚的成都旅行行程，预算 4000 元"，输出与图 2 风格高度一致
2. 输出中**完全不出现**：`Title:` / `Content:` / `URL:` / `File written successfully to:` / `Step N:` / `工具 X 返回的结果` 等字样
3. 长任务（>10s）期间用户能看到 progress 条更新，不黑屏
4. 点击"思考过程 ▼"能展开看到所有 progress 和 tool 调用名（不含原始内容）
5. 最终答 100% 中文 Markdown，含 emoji 标题、表格、要点列表

---

## 8. 待用户确认事项

请在以下选项中选择：

- **路线选择**：A / B（推荐）/ C / 其他
- **是否同步执行强化项 D**：D1 / D2 / D3 / D4 中具体要哪几个
- **是否保留思考过程折叠**（仅路线 B 相关）：是 / 否
- **优先级**：先做后端再做前端 / 同步推进
- **额外需求**：是否还想加哪些能力（如：导出对话为 PDF、分享对话链接、预设 system prompt 切换等）

确认后我再开始实施，每完成一阶段提交一次代码。
