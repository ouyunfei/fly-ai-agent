package com.fly.flyagent.advisor;

import com.fly.flyagent.app.LoveApp;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Set;
@SpringBootTest
public class PermissionAdvisorTest {
    @Resource
    private LoveApp loveApp;
    @Resource
    @Qualifier("dashscopeChatModel")
    private ChatModel chatModel;
    // 4. 创建 ChatClient Bean (注入 ChatModel)


    /**
     * 测试权限拦截 - 无权限时
     */
    @Test
    void testPermissionDenied() {
        // 创建需要权限的 ChatClient（不赋予权限）
        ChatClient chatClient = ChatClient.builder(chatModel)
                .defaultAdvisors(
                        new PermissionAdvisor(
                                List.of("ROLE_VIP_USER"),  // 需要 VIP 权限
                                "请先开通 VIP 会员",
                                -100,
                                null  // 默认提取器，用户无权限
                        )
                )
                .build();

        String message = "你好，我想使用 VIP 功能";
        String response = chatClient.prompt()
                .user(message)
                .call()
                .content();

        System.out.println("=== 权限拦截测试（无权限） ===");
        System.out.println("输入：" + message);
        System.out.println("输出：" + response);

        // 验证是否被权限拦截
        Assertions.assertTrue(response.contains("权限") || response.contains("VIP"));
    }


    /**
     * 测试权限拦截 - 有权限时
     */
    @Test
    void testPermissionAllowed() {
        // 创建 ChatClient 并赋予权限
        ChatClient chatClient = ChatClient.builder(chatModel)
                .defaultAdvisors(
                        new PermissionAdvisor(
                                List.of("ROLE_AI_USER"),
                                "您无权访问",
                                -100,
                                req -> Set.of("ROLE_AI_USER")  // 模拟用户拥有权限
                        )
                )
                .build();
        String message = "你好，我是合法用户";
        String response = chatClient.prompt()
                .user(message)
                .call()
                .content();

        System.out.println("=== 权限测试（有权限） ===");
        System.out.println("输入：" + message);
        System.out.println("输出：" + response);

        // 验证没有被权限拦截
        Assertions.assertFalse(response.contains("无权") || response.contains("权限不足"));
        Assertions.assertNotNull(response);
    }
}
