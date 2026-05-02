package com.fly.flyagent.agent;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * YuManus 不再是 Spring Bean(避免单例与每请求 new 的并发坑),
 * 测试与 controller 一致地通过 {@code new YuManus(allTools, chatModel)} 实例化。
 */
@SpringBootTest
class YuManusTest {

    @Resource
    private ToolCallback[] allTools;

    @Resource
    private ChatModel dashscopeChatModel;

    @Test
    void run() {
        YuManus yuManus = new YuManus(allTools, dashscopeChatModel);
        String userPrompt = """  
                我的另一半居住在上海静安区，请帮我找到 5 公里内合适的约会地点，  
                并结合一些网络图片，制定一份详细的约会计划，  
                并以 PDF 格式输出""";
        String answer = yuManus.run(userPrompt);
        Assertions.assertNotNull(answer);
    }
}
