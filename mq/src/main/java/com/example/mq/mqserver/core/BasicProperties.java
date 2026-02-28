package com.example.mq.mqserver.core;


import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
public class BasicProperties implements Serializable {
    //消息的唯一身份标识. 此处为了保证id的唯一性, 使用UUID来作为message id
    private String messageId;
    //是一个消息上带有的内容, 和bindingKey做匹配.
    //如果当前交换机类型是DIRECT, 此时routingkey 就表示要转发的队列名
    //如果当前的交换机类型是 FANOUT, 此时 routingKey 无意义(不使用).
    //如果当前的交换机类型是 TOPIC, 此时 routingKey 就要和 bindingKey 做匹配. 符合要求的才能转发给对应队列.
    private String routingKey;
    //这个属性表示消息是否要持久化. 1. 表示不持久化, 2. 表示持久化(RabbitMQ 就是这样搞的..)
    private int deliverMode = 1;


    @Override
    public String toString() {
        return "BasicProperties{" +
                "messageId='" + messageId + '\'' +
                ", routingKey='" + routingKey + '\'' +
                ", deliverMode=" + deliverMode +
                '}';
    }
}
