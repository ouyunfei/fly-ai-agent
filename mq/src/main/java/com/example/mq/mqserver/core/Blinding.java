package com.example.mq.mqserver.core;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Blinding {

    private String exchangeName;
    private String queueName;
    private String routingKey;
}
