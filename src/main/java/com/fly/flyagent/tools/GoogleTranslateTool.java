package com.fly.flyagent.tools;

import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;

public class GoogleTranslateTool {
    
    private static final String GOOGLE_TRANSLATE_URL = "https://translate.googleapis.com/translate_a/single";
    
    /**
     * 翻译文本
     * @param text 要翻译的文本
     * @param targetLang 目标语言 (zh:中文, en:英文)
     * @return 翻译结果
     */
    public String translate(String text, String targetLang) {
        try {
            String sourceLang = targetLang.equals("zh") ? "en" : "zh";
            
            String url = GOOGLE_TRANSLATE_URL + 
                "?client=gtx" +
                "&sl=" + sourceLang +
                "&tl=" + targetLang +
                "&dt=t" +
                "&q=" + java.net.URLEncoder.encode(text, "UTF-8");
            
            String response = HttpUtil.get(url);
            
            // 解析 Google 返回的 JSON 数组格式
            JSONArray jsonArray = new JSONArray(response);
            JSONArray translations = jsonArray.getJSONArray(0);
            
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < translations.size(); i++) {
                JSONArray item = translations.getJSONArray(i);
                result.append(item.getStr(0));
            }
            
            return result.toString();
            
        } catch (Exception e) {
            return "翻译失败: " + e.getMessage();
        }
    }
}