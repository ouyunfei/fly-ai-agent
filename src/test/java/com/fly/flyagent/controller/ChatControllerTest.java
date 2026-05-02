package com.fly.flyagent.controller;

import com.fly.flyagent.common.BaseResponse;
import com.fly.flyagent.exception.BusinessException;
import com.fly.flyagent.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@link ChatController} 的轻量单测,只校验响应结构不依赖 Spring Context,执行 < 1s,
 * 用来固化"成功 → BaseResponse,失败 → 由 GlobalExceptionHandler 接管"的契约。
 *
 * <p>历史上这里曾误用 {@code com.alibaba.nacos.api.model.v2.Result},导致响应体与
 * {@link com.fly.flyagent.exception.GlobalExceptionHandler} 返回的 {@link BaseResponse}
 * 形状不一致,前端解析会出问题。本测试就是为了防止再次回归。</p>
 */
class ChatControllerTest {

    private final ChatController controller = new ChatController();

    @Test
    void chat_success_returnsBaseResponseWithCodeZero() {
        BaseResponse<String> resp = controller.chat("hi");

        assertNotNull(resp, "响应不应为 null");
        assertEquals(0, resp.getCode(), "成功码应为 0");
        assertEquals("回复内容", resp.getData());
        assertEquals("ok", resp.getMessage());
    }

    @Test
    void chat_nullMessage_throwsBusinessException() {
        // null 时由 controller 抛出 BusinessException,
        // 实际 HTTP 响应由 GlobalExceptionHandler 转换为 BaseResponse;
        // 这里只验证抛错路径与错误码。
        BusinessException ex = assertThrows(BusinessException.class,
                () -> controller.chat(null));

        assertEquals(ErrorCode.PARAMS_ERROR.getCode(), ex.getCode());
        assertEquals("消息不能为空", ex.getMessage());
    }

    @Test
    void chat_emptyString_isStillSuccess() {
        // 边界:空串不等于 null,业务上当作合法输入,继续返回固定回复。
        BaseResponse<String> resp = controller.chat("");
        assertEquals(0, resp.getCode());
        assertEquals("回复内容", resp.getData());
        assertNotNull(resp.getMessage());
    }

    @Test
    void chat_responseShapeIsStable() {
        // 防御性检查:成功响应必须带 code/data/message 三字段,且 data 非空。
        BaseResponse<String> resp = controller.chat("anything");
        assertEquals(0, resp.getCode());
        assertNotNull(resp.getData());
        assertNotNull(resp.getMessage());
    }
}
