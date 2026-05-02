package com.fly.flyagent.tools;

import cn.hutool.core.io.FileUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import com.fly.flyagent.constants.FileConstant;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.io.File;

/**
 * 资源下载工具。返回紧凑 JSON,绝对路径不暴露。
 */
public class ResourceDownloadTool {

    @Tool(description = """
            Download a remote resource to the workspace download folder.
            Returns: { ok: boolean, fileName, bytes?: number, error?: string }
            """)
    public String downloadResource(
            @ToolParam(description = "URL of the resource to download") String url,
            @ToolParam(description = "Name of the file to save the downloaded resource") String fileName) {
        String fileDir = FileConstant.FILE_SAVE_DIR + "/download";
        String filePath = fileDir + "/" + fileName;
        try {
            FileUtil.mkdir(fileDir);
            File target = new File(filePath);
            HttpUtil.downloadFile(url, target);
            return new JSONObject()
                    .set("ok", true)
                    .set("fileName", fileName)
                    .set("bytes", target.length())
                    .toString();
        } catch (Exception e) {
            return new JSONObject()
                    .set("ok", false)
                    .set("fileName", fileName)
                    .set("error", "download_failed: " + e.getMessage())
                    .toString();
        }
    }
}