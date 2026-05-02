package com.fly.flyagent.agent;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * YuManus 不再是 Spring Bean,通过 {@code new} 构造,与 controller 行为一致。
 */
@SpringBootTest
class YuManusSearchTest {

    @Resource
    private ToolCallback[] allTools;

    @Resource
    private ChatModel dashscopeChatModel;

    private YuManus newAgent() {
        return new YuManus(allTools, dashscopeChatModel);
    }

    @Test
    void testWeatherQuery() {
        // 测试用例：天气查询（需要实时信息）
        String query = "今天上海的天气怎么样？";

        // 执行
        String result = newAgent().run(query);

        // 验证
        System.out.println("天气查询结果：" + result);
        // 验证结果不为空
        org.junit.jupiter.api.Assertions.assertNotNull(result);
        // 验证结果中包含天气相关信息
        org.junit.jupiter.api.Assertions.assertTrue(
            result.contains("度") || result.contains("℃") || result.contains("天气"),
            "结果应该包含天气信息"
        );
    }

    @Test
    void testNewsQuery() {
        // 测试用例：新闻查询（需要实时信息）
        String query = "最近有什么热门科技新闻？";

        String result = newAgent().run(query);

        System.out.println("新闻查询结果：" + result);
        org.junit.jupiter.api.Assertions.assertNotNull(result);
    }

    @Test
    void testCalculation() {
        // 测试用例：计算问题（不需要搜索）
        String query = "计算 123 * 456 等于多少？";

        String result = newAgent().run(query);

        System.out.println("计算结果：" + result);
        org.junit.jupiter.api.Assertions.assertTrue(
            result.contains("56088"),
            "结果应该包含计算结果 56088"
        );
    }

    @Test
    void testHistoryKnowledge() {
        // 测试用例：历史知识（不需要搜索）
        String query = "秦始皇统一六国是哪一年？";

        String result = newAgent().run(query);

        System.out.println("历史知识结果：" + result);
        org.junit.jupiter.api.Assertions.assertNotNull(result);
    }
}