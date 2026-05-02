package com.fly.flyagent.agent;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import com.fly.flyagent.agent.model.AgentState;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.ToolCallback;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 处理工具调用的基础代理类，具体实现了 think 和 act 方法，可以用作创建实例的父类
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Slf4j
public class ToolCallAgent extends ReActAgent {

    // 可用的工具
    private final ToolCallback[] availableTools;

    // 保存工具调用信息的响应结果（要调用那些工具）
    private ChatResponse toolCallChatResponse;

    // 工具调用管理者
    private final ToolCallingManager toolCallingManager;

    // 禁用 Spring AI 内置的工具调用机制，自己维护选项和消息上下文
    private final ChatOptions chatOptions;

    public ToolCallAgent(ToolCallback[] availableTools) {
        super();
        this.availableTools = availableTools;
        this.toolCallingManager = ToolCallingManager.builder().build();
        // 禁用 Spring AI 内置的工具调用机制，自己维护选项和消息上下文
        this.chatOptions = DashScopeChatOptions.builder()
                .withProxyToolCalls(true)
               // .withEnableSearch(true)  // 添加这行启用联网搜索
                .build();
    }

    /**
     * 思考:调用 LLM 决定下一步是否需要工具,以及调用哪些工具。
     * 返回值:true 表示有工具要调,false 表示无工具(LLM 直接回答或异常)。
     * <p>注意:本方法不再把 LLM 的思考文本推送给前端,仅写入日志。</p>
     */
    @Override
    public boolean think() {
        // 1. 拼接下一步提示词(告知 LLM 只输出极简下一步意图)
        if (StrUtil.isNotBlank(getNextStepPrompt())) {
            getMessageList().add(new UserMessage(getNextStepPrompt()));
        }
        // 2. 调用 LLM
        Prompt prompt = new Prompt(getMessageList(), this.chatOptions);
        try {
            ChatResponse chatResponse = getChatClient().prompt(prompt)
                    .system(getSystemPrompt())
                    .tools(availableTools)
                    .call()
                    .chatResponse();
            this.toolCallChatResponse = chatResponse;

            AssistantMessage assistantMessage = chatResponse.getResult().getOutput();
            List<AssistantMessage.ToolCall> toolCallList = assistantMessage.getToolCalls();

            // 日志内部观测,不推送到前端
            log.info("[{}] think: text=[{}], toolCalls={}", getName(),
                    StrUtil.maxLength(assistantMessage.getText(), 120), toolCallList.size());

            if (toolCallList.isEmpty()) {
                // LLM 直接给文本答案(不调工具);手动把它加入上下文,最终汇总时 LLM 可参考
                getMessageList().add(assistantMessage);
                return false;
            }
            // 需要调工具:工具调用时框架会自动把 assistantMessage 写入上下文
            return true;
        } catch (Exception e) {
            log.error("[{}] think error", getName(), e);
            getMessageList().add(new AssistantMessage("(思考过程异常,跳过此步)"));
            return false;
        }
    }

    /**
     * 行动:执行工具调用,返回**精简的 progress 文本**供前端展示,
     * 原始 tool result 保留在 messageList 中供最终汇总使用。
     * <p>返回值形如 {@code "调用工具: 网络搜索 「成都美食」"};terminate 或无工具返回空串。</p>
     */
    @Override
    public String act() {
        if (toolCallChatResponse == null || !toolCallChatResponse.hasToolCalls()) {
            return "";
        }
        // 1. 执行工具
        Prompt prompt = new Prompt(getMessageList(), this.chatOptions);
        ToolExecutionResult toolExecutionResult = toolCallingManager.executeToolCalls(prompt, toolCallChatResponse);
        setMessageList(toolExecutionResult.conversationHistory());

        // 2. 检查是否调用了 doTerminate
        ToolResponseMessage toolResponseMessage =
                (ToolResponseMessage) CollUtil.getLast(toolExecutionResult.conversationHistory());
        boolean terminateCalled = toolResponseMessage.getResponses().stream()
                .anyMatch(r -> "doTerminate".equals(r.name()));
        if (terminateCalled) {
            setState(AgentState.FINISHED);
            log.info("[{}] terminate tool called, loop will end", getName());
            return ""; // terminate 本身不需要推送
        }

        // 3. 从 AssistantMessage 拿到本次调用的 tool 列表和参数,生成友好 progress
        List<AssistantMessage.ToolCall> toolCalls =
                toolCallChatResponse.getResult().getOutput().getToolCalls();
        String progress = toolCalls.stream()
                .map(tc -> "调用工具: " + friendlyToolName(tc.name()) + formatToolArg(tc.name(), tc.arguments()))
                .collect(Collectors.joining(" · "));
        log.info("[{}] act -> {}", getName(), progress);
        return progress;
    }

    /** 工具的友好中文名,用于前端"思考过程"展示。 */
    private static String friendlyToolName(String toolName) {
        if (toolName == null) return "工具";
        return switch (toolName) {
            case "searchWithTavily"       -> "网络搜索";
            case "readFile"               -> "读取文件";
            case "writeFile"              -> "写入文件";
            case "scrapeWebPage"          -> "抓取网页";
            case "downloadResource"       -> "下载资源";
            case "executeTerminalCommand" -> "执行命令";
            case "generatePDF"            -> "生成 PDF";
            case "doTerminate"            -> "任务完成";
            default                       -> toolName;
        };
    }

    /** 从工具参数 JSON 里挑出最值得展示的那个字段,格式化为 「xxx」 。 */
    private static String formatToolArg(String toolName, String argsJson) {
        if (StrUtil.isBlank(argsJson) || toolName == null) return "";
        try {
            JSONObject args = JSONUtil.parseObj(argsJson);
            String key = switch (toolName) {
                case "searchWithTavily"       -> "query";
                case "scrapeWebPage"          -> "url";
                case "readFile", "writeFile",
                     "generatePDF", "downloadResource" -> "fileName";
                case "executeTerminalCommand" -> "command";
                default -> null;
            };
            if (key == null) return "";
            String val = args.getStr(key, "");
            if (StrUtil.isBlank(val)) return "";
            return " 「" + StrUtil.maxLength(val, 40) + "」";
        } catch (Exception e) {
            return "";
        }
    }
}