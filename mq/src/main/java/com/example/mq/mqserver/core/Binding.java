package com.example.mq.mqserver.core;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Binding {

    private String exchangeName;
    private String queueName;
    private String bindingKey;
    // Binding 这个东西, 依附于 Exchange 和 Queue 的!!!
    // 比如, 对于持久化来说, 如果 Exchange 和 Queue 任何一个都没有持久化,
    // 此时你针对 Binding 持久化是没有任何意义的
}
