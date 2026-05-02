package com.fly.flyagent.tools;

import org.springframework.ai.tool.annotation.Tool;

/**
 * 终止工具:让 ReAct 循环优雅退出。
 * 调用后 agent 会进入 FINISHED 状态,不会再触发 think/act,
 * 然后由 BaseAgent.streamFinalAnswer 生成最终答。
 */
public class TerminateTool {

    @Tool(description = """
            Terminate the multi-step reasoning loop ONLY when:
              - the user's request is fully fulfilled, OR
              - you cannot proceed further with the task.
            Returns: { ok: true }
            After calling this tool the system will automatically generate
            the final user-facing answer based on what you have collected,
            so DO NOT include the final answer text in any tool argument.
            """)
    public String doTerminate() {
        return "{\"ok\":true}";
    }
}