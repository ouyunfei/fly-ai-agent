package com.fly.flyagent.tools;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.profiles.active=local")
class TavilySearchToolTest {

    @Value("${tavily-api.api-key}")
    private String tavilyApiKey;

    @Test
    void testBasicSearch() {
        TavilySearchTool tavilySearchTool = new TavilySearchTool(tavilyApiKey);
        String query = "Java 编程语言";
        
        String result = tavilySearchTool.searchWithTavily(query);
        
        System.out.println("搜索结果：" + result);
        org.junit.jupiter.api.Assertions.assertNotNull(result);
    }
}