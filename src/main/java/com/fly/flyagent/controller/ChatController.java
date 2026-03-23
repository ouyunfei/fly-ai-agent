package com.fly.flyagent.controller;

import com.alibaba.nacos.api.model.v2.Result;
import com.fly.flyagent.exception.BusinessException;
import com.fly.flyagent.exception.ErrorCode;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChatController {
    
    @GetMapping("/chat")
    public Result<String> chat(String message) {
        if (message == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "消息不能为空"); // 会被 GlobalExceptionHandler 捕获
        }
        return Result.success("回复内容");
    }
}