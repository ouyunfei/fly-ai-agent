package com.fly.flyagent.tools;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/**
 * 网页抓取工具。返回紧凑 JSON,正文截断到 ~4KB,避免 token 爆炸。
 */
public class WebScrapingTool {

    /** 抓取正文最大字符数,防止把整页 HTML 倒进 LLM 上下文 */
    private static final int MAX_TEXT_LEN = 4000;

    @Tool(description = """
            Fetch and extract readable text from a web page.
            Returns: { ok: boolean, url, title?: string, text?: string, error?: string }
            text is plain extracted content (HTML stripped), capped to ~4KB.
            """)
    public String scrapeWebPage(@ToolParam(description = "URL of the web page to scrape") String url) {
        try {
            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (compatible; FlyAiAgent/1.0)")
                    .timeout(15000)
                    .get();
            String title = doc.title();
            String text  = StrUtil.maxLength(doc.body() != null ? doc.body().text() : "", MAX_TEXT_LEN);
            return new JSONObject()
                    .set("ok", true)
                    .set("url", url)
                    .set("title", title)
                    .set("text", text)
                    .toString();
        } catch (Exception e) {
            return new JSONObject()
                    .set("ok", false)
                    .set("url", url)
                    .set("error", "scrape_failed: " + e.getMessage())
                    .toString();
        }
    }
}