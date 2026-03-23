package com.fly.flyagent.tools;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.List;
import java.util.stream.Collectors;

public class TavilySearchTool {

    private static final String TAVILY_API_URL = "https://api.tavily.com/search";
    private final String apiKey;
    private final GoogleTranslateTool translateTool;

    public TavilySearchTool(String apiKey) {
        this.apiKey = apiKey;
        this.translateTool = new GoogleTranslateTool();
    }

    @Tool(description = "Search for information using Tavily AI Search Engine")
    public String searchWithTavily(
            @ToolParam(description = "Search query keyword") String query) {

        // 检测用户输入语言
        boolean isChinese = containsChinese(query);

        // 中文查询添加中文偏好
        String enhancedQuery = isChinese ? query + " 中文" : query;

        try {
            JSONObject requestBody = new JSONObject();
            requestBody.set("api_key", apiKey);
            requestBody.set("query", enhancedQuery);
            requestBody.set("search_depth", "basic");
            requestBody.set("max_results", 5);
            requestBody.set("include_answer", true);

            String response = HttpUtil.createPost(TAVILY_API_URL)
                    .body(requestBody.toString())
                    .header("Content-Type", "application/json")
                    .execute()
                    .body();

            JSONObject jsonObject = JSONUtil.parseObj(response);
            String answer = jsonObject.getStr("answer", "");
            JSONArray results = jsonObject.getJSONArray("results");

            // 方案二：中文查询但返回英文时，翻译 Answer
            if (isChinese && isEnglish(answer)) {
                answer = translateTool.translate(answer, "zh");
            }

            List<String> searchResults = results.stream().map(obj -> {
                JSONObject item = (JSONObject) obj;
                String title = item.getStr("title", "");
                String content = item.getStr("content", "");
                String url = item.getStr("url", "");
                return "Title: " + title + "\nContent: " + content + "\nURL: " + url;
            }).collect(Collectors.toList());

            StringBuilder result = new StringBuilder();
            if (!answer.isEmpty()) {
                result.append("Answer: ").append(answer).append("\n\n");
            }
            result.append("Search Results:\n\n");
            result.append(String.join("\n\n", searchResults));

            return result.toString();

        } catch (Exception e) {
            return "Error searching with Tavily: " + e.getMessage();
        }
    }

    // 判断是否包含中文
    private boolean containsChinese(String str) {
        if (StrUtil.isBlank(str)) return false;
        return str.codePoints().anyMatch(c -> c >= 0x4E00 && c <= 0x9FA5);
    }

    // 判断是否为英文（不包含中文）
    private boolean isEnglish(String str) {
        if (StrUtil.isBlank(str)) return false;
        return !containsChinese(str);
    }
}