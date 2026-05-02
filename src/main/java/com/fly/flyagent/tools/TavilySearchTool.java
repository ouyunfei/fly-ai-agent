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

    /**
     * 调用 Tavily 搜索,返回紧凑 JSON 给 LLM 作为内部参考。
     * <p>LLM 必须基于这些数据用自然语言、Markdown 结构化地重新组织答案,
     * 不得原文抄送给最终用户(包括 url 字段)。</p>
     */
    @Tool(description = """
            Search the web for up-to-date information.
            Returns a compact JSON object with fields:
              { ok: boolean, answer?: string, results?: [{title, snippet, url}], error?: string }
            IMPORTANT: do NOT copy raw url / title / snippet text into your final answer to the user.
            Use these fields only as reference; rephrase and synthesize a clean Chinese Markdown response.
            """)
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

            // 中文查询但返回英文时,翻译 Answer
            if (isChinese && isEnglish(answer)) {
                answer = translateTool.translate(answer, "zh");
            }

            // 紧凑 JSON,每条结果限长以控制 token
            List<JSONObject> compactResults = results == null ? List.of() :
                    results.stream().map(obj -> {
                        JSONObject item = (JSONObject) obj;
                        return new JSONObject()
                                .set("title",   StrUtil.maxLength(item.getStr("title", ""),   80))
                                .set("snippet", StrUtil.maxLength(item.getStr("content", ""), 240))
                                .set("url",     item.getStr("url", ""));
                    }).collect(Collectors.toList());

            JSONObject result = new JSONObject()
                    .set("ok", true)
                    .set("answer", answer)
                    .set("results", compactResults);
            return result.toString();

        } catch (Exception e) {
            JSONObject err = new JSONObject()
                    .set("ok", false)
                    .set("error", "search_failed: " + e.getMessage());
            return err.toString();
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