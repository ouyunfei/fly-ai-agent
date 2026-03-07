package com.example.mq.common;


import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
public class BasicReturns implements Serializable {
    //表示一次请求/ 响应的唯一id.用来把响应和请求对上.
    // 用来标识唯一的请求和响应.
    protected String rid;
    // 用来标识一个 channel
    protected String channelId;
    // 表示当前这个远程调用方法的返回值
    protected boolean ok;
}
