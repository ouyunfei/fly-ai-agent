package com.fly.flyagent.tools;


import cn.hutool.core.io.FileUtil;
import cn.hutool.json.JSONObject;
import com.fly.flyagent.constants.FileConstant;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/**
 * 文件读写工具。所有方法均返回紧凑 JSON,绝对路径只对内部可见,
 * 不暴露给 LLM/用户,防止"File written successfully to: e:/JAVASE/..."这类信息泄漏。
 */
public class FileOperationTool {

    private final String FILE_DIR = FileConstant.FILE_SAVE_DIR + "/file";

    @Tool(description = """
            Read text content from a file under the workspace.
            Returns: { ok: boolean, fileName, content?: string, error?: string }
            """)
    public String readFile(@ToolParam(description = "Name of the file to read") String fileName) {
        String filePath = FILE_DIR + "/" + fileName;
        try {
            String content = FileUtil.readUtf8String(filePath);
            return new JSONObject()
                    .set("ok", true)
                    .set("fileName", fileName)
                    .set("content", content)
                    .toString();
        } catch (Exception e) {
            return new JSONObject()
                    .set("ok", false)
                    .set("fileName", fileName)
                    .set("error", "read_failed: " + e.getMessage())
                    .toString();
        }
    }

    @Tool(description = """
            Write text content to a file under the workspace.
            Returns: { ok: boolean, fileName, bytes?: number, error?: string }
            Do NOT mention raw file path in your final answer to the user.
            """)
    public String writeFile(@ToolParam(description = "Name of the file to write") String fileName,
                            @ToolParam(description = "Content to write to the file") String content) {
        String filePath = FILE_DIR + "/" + fileName;
        try {
            FileUtil.mkdir(FILE_DIR);
            FileUtil.writeUtf8String(content, filePath);
            return new JSONObject()
                    .set("ok", true)
                    .set("fileName", fileName)
                    .set("bytes", content == null ? 0 : content.getBytes(java.nio.charset.StandardCharsets.UTF_8).length)
                    .toString();
        } catch (Exception e) {
            return new JSONObject()
                    .set("ok", false)
                    .set("fileName", fileName)
                    .set("error", "write_failed: " + e.getMessage())
                    .toString();
        }
    }
}
