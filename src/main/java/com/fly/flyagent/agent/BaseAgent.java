package com.fly.flyagent.agent;

import cn.hutool.core.util.StrUtil;
import com.fly.flyagent.agent.model.AgentState;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * 抽象基础代理类，用于管理代理状态和执行流程。
 * <p>
 * 提供状态转换、内存管理和基于步骤的执行循环的基础功能。
 * 子类必须实现 step 方法。
 * <p>
 * 本类对外提供 3 种驱动方式:
 * <ul>
 *   <li>{@link #run(String)}          —— 同步运行,返回拼接好的中间结果(仅用于调试)</li>
 *   <li>{@link #runStream(String)}    —— 旧版 SseEmitter 流式(已委派给新版 runFluxStream)</li>
 *   <li>{@link #runFluxStream(String)} —— 推荐,返回 {@link Flux} 的 {@link ServerSentEvent},
 *       区分 3 种 event:
 *       <ul>
 *         <li>{@code progress} —— 思考/工具调用等过程状态,供前端"思考过程"折叠区展示</li>
 *         <li>{@code answer}   —— ReAct 循环结束后流式生成的最终回答,逐 token 推送</li>
 *         <li>{@code done}     —— 结束信号</li>
 *       </ul>
 *   </li>
 * </ul>
 */
@Data
@Slf4j
public abstract class BaseAgent {

    // ---------------- SSE event 类型常量(前后端契约) ----------------
    public static final String EVENT_PROGRESS = "progress";
    public static final String EVENT_ANSWER   = "answer";
    public static final String EVENT_DONE     = "done";

    // 核心属性
    private String name;

    // 提示词
    private String systemPrompt;
    private String nextStepPrompt;
    /** 最终汇总提示词,用于 ReAct 循环结束后的流式收尾调用 */
    private String summaryPrompt;

    // 代理状态
    private AgentState state = AgentState.IDLE;

    // 执行步骤控制
    private int currentStep = 0;
    private int maxSteps = 10;

    // LLM 大模型
    private ChatClient chatClient;

    // Memory 记忆（需要自主维护会话上下文）
    private List<Message> messageList = new ArrayList<>();

    /**
     * 运行代理
     *
     * @param userPrompt 用户提示词
     * @return 执行结果
     */
    public String run(String userPrompt) {
        // 1、基础校验
        if (this.state != AgentState.IDLE) {
            throw new RuntimeException("Cannot run agent from state: " + this.state);
        }
        if (StrUtil.isBlank(userPrompt)) {
            throw new RuntimeException("Cannot run agent with empty user prompt");
        }
        // 2、执行，更改状态
        this.state = AgentState.RUNNING;
        // 记录消息上下文
        messageList.add(new UserMessage(userPrompt));
        // 保存结果列表
        List<String> results = new ArrayList<>();
        try {
            // 执行循环
            for (int i = 0; i < maxSteps && state != AgentState.FINISHED; i++) {
                int stepNumber = i + 1;
                currentStep = stepNumber;
                log.info("Executing step {}/{}", stepNumber, maxSteps);
                // 单步执行
                String stepResult = step();
                String result = "Step " + stepNumber + ": " + stepResult;
                results.add(result);
            }
            // 检查是否超出步骤限制
            if (currentStep >= maxSteps) {
                state = AgentState.FINISHED;
                results.add("Terminated: Reached max steps (" + maxSteps + ")");
            }
            return String.join("\n", results);
        } catch (Exception e) {
            state = AgentState.ERROR;
            log.error("error executing agent", e);
            return "执行错误" + e.getMessage();
        } finally {
            // 3、清理资源
            this.cleanup();
        }
    }

    /**
     * 运行代理(Reactor 流式输出,推荐)。
     * <p>
     * 返回一个 {@link Flux} 的 {@link ServerSentEvent}<String>,其中:
     * <ul>
     *   <li>{@code event:progress} —— ReAct 循环中每一步的精简状态文本</li>
     *   <li>{@code event:answer}   —— 循环结束后基于 {@link #summaryPrompt} 流式生成的最终回答(逐 token)</li>
     *   <li>{@code event:done}     —— 结束信号(data 为空)</li>
     * </ul>
     * 前端通过 EventSource 分别监听这 3 种 event,做到"思考过程折叠 + 最终答展开"的效果。
     *
     * @param userPrompt 用户输入
     * @return SSE Flux
     */
    public Flux<ServerSentEvent<String>> runFluxStream(String userPrompt) {
        Sinks.Many<ServerSentEvent<String>> sink = Sinks.many().unicast().onBackpressureBuffer();

        CompletableFuture.runAsync(() -> {
            try {
                // 1. 前置校验
                if (this.state != AgentState.IDLE) {
                    sink.tryEmitNext(sseEvent(EVENT_PROGRESS, "代理状态异常: " + this.state));
                    sink.tryEmitNext(sseEvent(EVENT_DONE, ""));
                    sink.tryEmitComplete();
                    return;
                }
                if (StrUtil.isBlank(userPrompt)) {
                    sink.tryEmitNext(sseEvent(EVENT_PROGRESS, "输入为空"));
                    sink.tryEmitNext(sseEvent(EVENT_DONE, ""));
                    sink.tryEmitComplete();
                    return;
                }

                // 2. 初始化
                this.state = AgentState.RUNNING;
                messageList.add(new UserMessage(userPrompt));
                sink.tryEmitNext(sseEvent(EVENT_PROGRESS, "分析需求..."));

                // 3. ReAct 循环: 静默跑完,只推送精简的 progress 状态
                for (int i = 0; i < maxSteps && state != AgentState.FINISHED; i++) {
                    currentStep = i + 1;
                    log.info("[{}] step {}/{}", name, currentStep, maxSteps);
                    String progress = step();
                    if (StrUtil.isNotBlank(progress)) {
                        sink.tryEmitNext(sseEvent(EVENT_PROGRESS, progress));
                    }
                }
                if (currentStep >= maxSteps && state != AgentState.FINISHED) {
                    state = AgentState.FINISHED;
                    sink.tryEmitNext(sseEvent(EVENT_PROGRESS, "已达最大步数,开始整理回答"));
                }

                // 4. 流式最终回答
                sink.tryEmitNext(sseEvent(EVENT_PROGRESS, "整理回答..."));
                streamFinalAnswer(sink);

                // 5. 完成
                sink.tryEmitNext(sseEvent(EVENT_DONE, ""));
                sink.tryEmitComplete();
            } catch (Exception e) {
                state = AgentState.ERROR;
                log.error("runFluxStream error", e);
                sink.tryEmitNext(sseEvent(EVENT_PROGRESS, "执行错误: " + e.getMessage()));
                sink.tryEmitNext(sseEvent(EVENT_ANSWER, "抱歉,刚才在处理你的请求时出现了问题,请稍后再试。"));
                sink.tryEmitNext(sseEvent(EVENT_DONE, ""));
                sink.tryEmitComplete();
            } finally {
                this.cleanup();
            }
        });

        return sink.asFlux();
    }

    /**
     * 向 LLM 发起一次"无工具"的流式调用,基于 {@link #summaryPrompt} +
     * 整个 {@link #messageList}(含此前所有思考与工具返回) 生成最终答,
     * 逐 token 推送为 {@code event:answer}。
     *
     * <p>关键点:此调用<strong>不带 tools</strong>,因此 LLM 只会"答",不会再次调用工具,
     * 彻底切断"工具原始数据进入最终答"的链路。</p>
     */
    private void streamFinalAnswer(Sinks.Many<ServerSentEvent<String>> sink) {
        if (StrUtil.isBlank(summaryPrompt) || chatClient == null) {
            sink.tryEmitNext(sseEvent(EVENT_ANSWER, "(未配置 summaryPrompt,无法生成最终回答)"));
            return;
        }
        try {
            // 在历史末尾追加一条 user 请求,提示 LLM 这次要输出最终答
            List<Message> finalMessages = new ArrayList<>(messageList);
            finalMessages.add(new UserMessage("请按上述输出规范,基于以上所有信息,直接给用户最终回答。"));
            Prompt finalPrompt = new Prompt(finalMessages);

            CountDownLatch latch = new CountDownLatch(1);
            chatClient.prompt(finalPrompt)
                    .system(summaryPrompt)
                    .stream()
                    .content()
                    .doOnNext(chunk -> {
                        if (StrUtil.isNotEmpty(chunk)) {
                            sink.tryEmitNext(sseEvent(EVENT_ANSWER, chunk));
                        }
                    })
                    .doOnError(err -> {
                        log.error("streamFinalAnswer error", err);
                        sink.tryEmitNext(sseEvent(EVENT_ANSWER,
                                "\n\n(生成最终回答时出现问题,已保存过程数据。)"));
                        latch.countDown();
                    })
                    .doOnComplete(latch::countDown)
                    .subscribe();
            // 等待流完成;设置 5 分钟上限,与原 SSE 超时一致
            if (!latch.await(300, TimeUnit.SECONDS)) {
                log.warn("streamFinalAnswer timed out");
            }
        } catch (Exception e) {
            log.error("streamFinalAnswer fatal error", e);
            sink.tryEmitNext(sseEvent(EVENT_ANSWER, "(最终汇总失败: " + e.getMessage() + ")"));
        }
    }

    /**
     * 构造一个 {@link ServerSentEvent}。event 名称对应前端 EventSource 的 addEventListener。
     */
    protected ServerSentEvent<String> sseEvent(String eventName, String data) {
        return ServerSentEvent.<String>builder(data).event(eventName).build();
    }

    /**
     * 兼容旧接口:基于 runFluxStream 适配为 SseEmitter,使旧端点无需改动即可受益。
     * 旧 SseEmitter 不支持 event 类型,因此统一把 progress / answer / done 都转为 data-only。
     *
     * @deprecated 推荐改用 {@link #runFluxStream(String)} 走新 SSE event 协议
     */
    @Deprecated
    public SseEmitter runStream(String userPrompt) {
        SseEmitter emitter = new SseEmitter(300_000L); // 5 分钟
        runFluxStream(userPrompt).subscribe(
                event -> {
                    try {
                        emitter.send(event.data());
                    } catch (IOException e) {
                        emitter.completeWithError(e);
                    }
                },
                emitter::completeWithError,
                emitter::complete
        );
        emitter.onTimeout(() -> {
            this.state = AgentState.ERROR;
            this.cleanup();
            log.warn("SSE connection timeout");
        });
        return emitter;
    }

    /**
     * 定义单个步骤。
     * <p>
     * 返回精简的 progress 文本(例如 {@code "调用工具: 网络搜索 「成都美食」"}),
     * 空字符串代表"无需推送"(例如内部思考或 terminate)。
     * <p>
     * 注意:原始工具返回数据应保留在 {@link #messageList} 中供最终汇总使用,不要塞到返回值里。
     */
    public abstract String step();

    /**
     * 清理资源
     */
    protected void cleanup() {
        // 子类可以重写此方法来清理资源
        // 清理会话消息
        if (this.messageList != null) {
            this.messageList.clear();
        }
        // 重置运行状态
        this.state = AgentState.IDLE;
        this.currentStep = 0;
    }
}