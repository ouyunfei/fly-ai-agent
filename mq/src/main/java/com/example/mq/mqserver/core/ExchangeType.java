package com.example.mq.mqserver.core;

import lombok.Getter;
@Getter
public enum ExchangeType {
    /**
     * 直连交换机：消息根据路由键精确匹配队列绑定的路由键进行投递
     */
    DIRECT(0),
    
    /**
     * 扇出交换机：消息广播到所有绑定到该交换机的队列，忽略路由键
     */
    FANOUT(1),
    
    /**
     * 主题交换机：消息根据路由键与队列绑定的模式进行模糊匹配投递
     */
    TOPIC(2);

    private final int type;

    private ExchangeType(int type) {
        this.type = type;
    }

//    public int getType() {
//        return type;
//    }
}
