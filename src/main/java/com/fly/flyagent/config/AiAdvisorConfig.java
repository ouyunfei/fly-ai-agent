package com.fly.flyagent.config;
import com.fly.flyagent.advisor.PermissionAdvisor;
import com.fly.flyagent.advisor.SensitiveWordAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Bean;

import java.util.List;



public class AiAdvisorConfig {
    // 1. 定义敏感词

    public static final List<String> badWords = List.of("炸弹", "暴力", "非法");
    // 2. 定义所需权限

    public static final List<String> requiredPerms = List.of("ROLE_AI_USER");

    // 3. 创建 Advisor
// PermissionAdvisor order = -100 (先执行)
    PermissionAdvisor permAdvisor = new PermissionAdvisor(requiredPerms, "您无权访问此功能", -100, null);

    // SensitiveWordAdvisor order = 0 (后执行)
    SensitiveWordAdvisor wordAdvisor = new SensitiveWordAdvisor(badWords, "包含违禁词", 0);

    // 4. 创建 ChatClient Bean (注入 ChatModel)
    @Bean
    public ChatClient chatClient(ChatModel chatModel, PermissionAdvisor permAdvisor, SensitiveWordAdvisor wordAdvisor) {
        return ChatClient.builder(chatModel)
                .defaultAdvisors(permAdvisor, wordAdvisor)
                .build();
    }
}
