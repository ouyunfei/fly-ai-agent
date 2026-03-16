package com.fly.flyagent.advisor;

import com.alibaba.nacos.client.naming.utils.CollectionUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.advisor.api.*;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * 权限校验 Advisor
 * 职责：校验当前用户是否有权限执行该请求。
 * 
 * 注意：需要通过 adviseContext 传递用户信息，或者从 ThreadLocal/SecurityContext 获取。
 * 本示例假设用户权限信息存储在 advisedRequest.adviseContext() 中，key 为 "userPermissions"。
 */
@Slf4j
public class PermissionAdvisor implements CallAroundAdvisor, StreamAroundAdvisor {

    private static final String DEFAULT_DENY_MSG = "权限不足，您没有执行此操作的许可。";
    private static final int DEFAULT_ORDER = -100; // 默认优先级高于敏感词校验（先验权，后验词）

    private final List<String> requiredPermissions;
    private final String denyMessage;
    private final int order;
    
    // 可选：自定义提取用户权限的函数，增加灵活性
    private final Function<AdvisedRequest, Set<String>> permissionExtractor;

    public PermissionAdvisor(List<String> requiredPermissions) {
        this(requiredPermissions, DEFAULT_DENY_MSG, DEFAULT_ORDER, null);
    }

    public PermissionAdvisor(List<String> requiredPermissions, String denyMessage, int order, Function<AdvisedRequest, Set<String>> extractor) {
        this.requiredPermissions = requiredPermissions != null ? requiredPermissions : List.of();
        this.denyMessage = denyMessage != null ? denyMessage : DEFAULT_DENY_MSG;
        this.order = order;
        // 默认提取器：从 context 中获取 "userPermissions" (Set<String>)
        this.permissionExtractor = extractor != null ? extractor : req -> {
            Object perms = req.adviseContext().get("userPermissions");
            if (perms instanceof Set) {
                return (Set<String>) perms;
            }
            return Set.of(); // 默认无权限
        };
    }

    @Override
    public String getName() {
        return "PermissionAdvisor";
    }

    @Override
    public int getOrder() {
        return this.order;
    }

    /**
     * 核心校验：检查用户权限
     */
    private boolean hasAccess(AdvisedRequest request) {
        if (CollectionUtils.isEmpty(this.requiredPermissions)) {
            return true; // 不需要特定权限，直接通过
        }

        Set<String> userPerms = permissionExtractor.apply(request);
        
        // 检查用户是否拥有所有需要的权限 (或者改为 anyMatch 只要有一个即可)
        boolean hasAll = this.requiredPermissions.stream().allMatch(userPerms::contains);

        if (!hasAll) {
            log.warn("Permission denied. Required: {}, User has: {}", this.requiredPermissions, userPerms);
        }
        return hasAll;
    }

    private AdvisedResponse createDenyResponse(AdvisedRequest request) {
        ChatResponse response = ChatResponse.builder()
                .generations(List.of(new Generation(new AssistantMessage(this.denyMessage))))
                .build();
        return new AdvisedResponse(response, request.adviseContext());
    }

    @Override
    public AdvisedResponse aroundCall(AdvisedRequest request, CallAroundAdvisorChain chain) {
        if (!hasAccess(request)) {
            return createDenyResponse(request);
        }
        return chain.nextAroundCall(request);
    }

    @Override
    public Flux<AdvisedResponse> aroundStream(AdvisedRequest request, StreamAroundAdvisorChain chain) {
        if (!hasAccess(request)) {
            return Flux.just(createDenyResponse(request));
        }
        return chain.nextAroundStream(request);
    }
}