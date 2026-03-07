package com.example.mq.common;


import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// 响应报文
public class Response {
    // 响应类型
    private  int type;
    // 响应长度
    private int length;
    // 响应体
    private byte[] payload;
}
