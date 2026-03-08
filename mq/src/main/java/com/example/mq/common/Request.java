package com.example.mq.common;


import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
//请求报文
public class Request {
    private int type;
    private int length;
    private byte[] payload;

}
