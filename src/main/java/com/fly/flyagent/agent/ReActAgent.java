    package com.fly.flyagent.agent;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;

/**
 * ReAct (Reasoning and Acting) 模式的代理抽象类
 * 实现了思考-行动的循环模式
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Slf4j
public abstract class ReActAgent extends BaseAgent {

    /**
     * 处理当前状态并决定下一步行动
     *
     * @return 是否需要执行行动，true表示需要执行，false表示不需要执行
     */
    public abstract boolean think();

    /**
     * 执行决定的行动
     *
     * @return 行动执行结果
     */
    public abstract String act();

    /**
     * 执行单个步骤：思考和行动。
     * <p>
     * 返回值含义已与新的 runFluxStream 契约对齐:
     * <ul>
     *   <li>非空字符串 → 作为 {@code progress} 事件推送给前端(形如
     *       {@code "调用工具: 网络搜索 「成都美食」"})</li>
     *   <li>空字符串   → 静默,不推送(内部思考、terminate、直接回答、异常都属于此类)</li>
     * </ul>
     * <p>
     * 另外:若 {@code think()} 返回 false(LLM 直接给了文本答案,或思考异常),
     * 视为循环可以终止,置 state=FINISHED 避免继续空转浪费 token。
     */
    @Override
    public String step() {
        try {
            boolean shouldAct = think();
            if (!shouldAct) {
                // LLM 没调工具:已在 think 里把 assistantMessage 加入 messageList,
                // 或 think 出异常已写入错误消息。两种情况都让外层循环停下。
                setState(com.fly.flyagent.agent.model.AgentState.FINISHED);
                return "";
            }
            return act();
        } catch (Exception e) {
            log.error("step failed", e);
            return "";
        }
    }

}