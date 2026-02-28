package com.example.mq.mqserver.core;

import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;

@Setter
@Getter
public class MSGQueue {
    //表示队列身份
    private String name;
    //表示队列是否持久化, true 表示持久化, false 表示不持久化
    private boolean durable = false;
    //这个属性为true,表示队列只能被一个消费者消费, 如果为false表示大家都能使用
    //这个 独占 功能, 也是先把字段列在这里,具体独占功能暂时先不实现.
    private boolean exclusive = false;
    // 为 true 表示没有人使用之后, 就自动删除. false 则是不会自动删除.
    // 这个 自动删除 功能, 也是先把字段列在这里, 具体的独占功能暂时先不实现
    private boolean autoDelete = false;
    //也是扩展参数. 当前也是先列在这里, 先暂时不实现.
    private Map<String, Object> arguments = new HashMap<>();


}
