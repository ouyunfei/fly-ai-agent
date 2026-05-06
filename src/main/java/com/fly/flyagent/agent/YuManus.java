package com.fly.flyagent.agent;

import com.fly.flyagent.advisor.MyLoggerAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 注意:本类<b>不是</b> Spring 单例 Bean。
 * <p>BaseAgent 中包含 {@code messageList}、{@code currentStep}、{@code state}
 * 等可变实例字段,无法在多请求间共享。controller 为每次请求显式 {@code new YuManus(...)},
 * 因此必须移除 {@code @Component} 否则启动时会创建一个无人使用的、且线程不安全的单例。</p>
 */
public class YuManus extends ToolCallAgent {

    /**
     * 系统提示词:身份 + 工具使用纪律 + 输出规范。
     * 注意:本提示词只在 ReAct(思考-行动)循环内使用,
     * 用户最终看到的"完整回答"由 SUMMARY_PROMPT 配合流式生成。
     */
    public static final String SYSTEM_PROMPT = """
            你是「云手」(YuManus),一个能调用工具完成复杂任务的中文 AI 助手。
            
            【工作模式】
            你处于「思考-行动」循环中:
              1. 分析用户需求,判断需要哪些信息
              2. 调用合适的工具收集信息(每个工具返回紧凑 JSON,仅供你内部参考)
              3. 信息齐全后,调用 `doTerminate` 工具结束循环
              4. 系统会自动基于你收集的全部信息生成一份精炼的最终回答给用户
            
            【工具使用纪律】
            - 工具返回的 JSON(包含 url、fileName、snippet 等字段)只是给你内部参考,
              绝对不要原文复制到任何文本里。
            - 不要在思考或工具参数里编写"最终回答的正文"——最终回答由系统统一生成。
            - 信息够用就调用 `doTerminate`,不要为了凑步数继续无意义地调用工具。
            - 单个任务最多调 5 ~ 8 次工具,通常 2 ~ 3 次足够。
            """;

    /**
     * 每一轮思考的辅助提示。注意:
     * - 不再要求"解释工具结果"(那会鼓励模型把原始结果输出到 step 文本里)
     * - 改为引导模型只产出"下一步要做什么"的简短计划
     */
    public static final String NEXT_STEP_PROMPT = """
            根据用户需求与已收集的信息,选择下一步行动:
            - 若信息已足够,直接调用 `doTerminate` 结束。
            - 若仍需信息,选择最合适的 1 个工具调用(避免重复调用同一工具同一参数)。
            只输出极简的"下一步意图"(20 字以内),不要展开解释,不要复述工具结果。
            """;

    /**
     * 最终汇总提示词:在 ReAct 循环结束后,系统会用这段 prompt 加上完整 messageList,
     * 通过流式 API 直接产出给用户看的最终回答。
     */
    public static final String SUMMARY_PROMPT = """
            现在请基于上面所有收集到的信息,直接给用户一份完整、精炼、结构化的最终回答。
            
            【输出规范】(必须严格遵守)
            1. 全程使用简体中文。
            2. 用 Markdown 组织答案:必要时使用 ## 二级标题、### 三级标题、表格、有序/无序列表。
            3. 开头给一句话总览或核心结论(20~60 字),不要寒暄。
            4. 涉及对比、清单类信息(预算、行程、必吃榜)优先使用 Markdown 表格。
            5. 重要数字与名词加粗;每个二级标题前可以配一个 emoji,但不滥用。
            6. 绝对不要输出:
               - 原始 URL、链接列表、参考文献编号
               - 工具名称(如 tavilySearch、writeFile)、文件路径、Step 编号
               - "我搜索了""我调用了 XX 工具"等过程性陈述
               - JSON 字段名(title / snippet / url / ok / error 等)
            7. 信息来源不足或矛盾时,标注"以最新公开信息为准";不要编造。
            8. 不要在结尾加"以上就是""希望对你有帮助"等套话。
            
            直接开始正文。
            """;

    public YuManus(ToolCallback[] allTools, ChatModel dashscopeChatModel) {
        this(allTools, dashscopeChatModel, null);
    }

    public YuManus(ToolCallback[] allTools, ChatModel dashscopeChatModel, ToolCallbackProvider mcpToolProvider) {
        super(mergeTools(allTools, mcpToolProvider));
        this.setName("yuManus");
        this.setSystemPrompt(SYSTEM_PROMPT);
        this.setNextStepPrompt(NEXT_STEP_PROMPT);
        this.setSummaryPrompt(SUMMARY_PROMPT);
        this.setMaxSteps(10);
        // 初始化客户端
        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)
                .defaultAdvisors(new MyLoggerAdvisor())
                .build();
        this.setChatClient(chatClient);
    }

    private static ToolCallback[] mergeTools(ToolCallback[] localTools, ToolCallbackProvider mcpToolProvider) {
        List<ToolCallback> merged = new ArrayList<>();
        if (localTools != null) {
            merged.addAll(Arrays.asList(localTools));
        }
        if (mcpToolProvider != null) {
            for (var cb : mcpToolProvider.getToolCallbacks()) {
                if (cb instanceof ToolCallback tc) {
                    merged.add(tc);
                }
            }
        }
        return merged.toArray(new ToolCallback[0]);
    }
}
