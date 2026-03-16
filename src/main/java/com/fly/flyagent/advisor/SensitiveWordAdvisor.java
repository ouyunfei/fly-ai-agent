package com.fly.flyagent.advisor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.advisor.api.*;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.util.CollectionUtils;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * 敏感词校验 Advisor
 * 职责：仅检查用户输入是否包含违禁词，命中则直接阻断。
 */
@Slf4j
public class SensitiveWordAdvisor implements CallAroundAdvisor, StreamAroundAdvisor {

    private static final String DEFAULT_BLOCK_MSG = "您的输入包含敏感词汇，无法继续对话。";
    private static final int DEFAULT_ORDER = 0;

    private final List<String> sensitiveWords;
    private final String blockMessage;
    private final int order;

    public SensitiveWordAdvisor(List<String> sensitiveWords) {
        this(sensitiveWords, DEFAULT_BLOCK_MSG, DEFAULT_ORDER);
    }

    public SensitiveWordAdvisor(List<String> sensitiveWords, String blockMessage, int order) {
        this.sensitiveWords = sensitiveWords != null ? sensitiveWords : List.of();
        this.blockMessage = blockMessage != null ? blockMessage : DEFAULT_BLOCK_MSG;
        this.order = order;
    }

    @Override
    public String getName() {
        return "SensitiveWordAdvisor";
    }

    @Override
    public int getOrder() {
        return this.order;
    }

    /**
     * 核心校验：检查是否包含敏感词
     */
    private boolean isBlocked(String userText) {
        if (CollectionUtils.isEmpty(this.sensitiveWords)) {
            return false;
        }
        // 简单的包含匹配，如需高性能可引入 AC 自动机或 DFA 算法
        return this.sensitiveWords.stream().anyMatch(word -> userText.contains(word));
    }

    private AdvisedResponse createBlockResponse(AdvisedRequest request) {
        log.warn("Sensitive word detected in input: [{}]", request.userText());
        ChatResponse response = ChatResponse.builder()
                .generations(List.of(new Generation(new AssistantMessage(this.blockMessage))))
                .build();
        return new AdvisedResponse(response, request.adviseContext());
    }

    @Override
    public AdvisedResponse aroundCall(AdvisedRequest request, CallAroundAdvisorChain chain) {
        if (isBlocked(request.userText())) {
            return createBlockResponse(request);
        }
        return chain.nextAroundCall(request);
    }

    @Override
    public Flux<AdvisedResponse> aroundStream(AdvisedRequest request, StreamAroundAdvisorChain chain) {
        if (isBlocked(request.userText())) {
            return Flux.just(createBlockResponse(request));
        }
        return chain.nextAroundStream(request);
    }
}