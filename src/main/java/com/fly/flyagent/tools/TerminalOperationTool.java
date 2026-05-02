package com.fly.flyagent.tools;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * 终端操作工具。返回紧凑 JSON,stdout 截断到 ~4KB。
 */
public class TerminalOperationTool {

    private static final int MAX_OUTPUT_LEN = 4000;

    @Tool(description = """
            Execute a Windows shell command. Use with caution.
            Returns: { ok: boolean, exitCode: number, output?: string, error?: string }
            output is captured stdout/stderr, capped to ~4KB.
            """)
    public String executeTerminalCommand(@ToolParam(description = "Command to execute in the terminal") String command) {
        StringBuilder output = new StringBuilder();
        int exitCode = -1;
        try {
            ProcessBuilder builder = new ProcessBuilder("cmd.exe", "/c", command).redirectErrorStream(true);
            Process process = builder.start();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null && output.length() < MAX_OUTPUT_LEN * 2) {
                    output.append(line).append('\n');
                }
            }
            exitCode = process.waitFor();
            return new JSONObject()
                    .set("ok", exitCode == 0)
                    .set("exitCode", exitCode)
                    .set("output", StrUtil.maxLength(output.toString(), MAX_OUTPUT_LEN))
                    .toString();
        } catch (IOException | InterruptedException e) {
            return new JSONObject()
                    .set("ok", false)
                    .set("exitCode", exitCode)
                    .set("error", "exec_failed: " + e.getMessage())
                    .toString();
        }
    }
}