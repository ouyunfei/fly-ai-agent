package com.example.mq.mqserver.core;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
public class Exchange {
    //此处用name 来作为交换机的身份标识(唯一的)
    private String name;
    //交换机类型,DIRECT,FANOUT,TOPIC
    private ExchangeType type = ExchangeType.DIRECT;
    //改交换机是否要持久化存储, true表示需要持久化;false表示不需要持久化.
    private boolean durable = false;
    //如果当前交换机, 没人使用了,就会自动被删除.
    //这个属性暂时先列在这里,后续的代码中并没有真的实现这个自动删除功能(RabbitMQ 是有)
    private boolean autoDelete =  false;
    //arguments表示的是创建交换机时指定的一些额外的参数选项. 后续代码中并没有实现对应的功能,先列出来
    //为了把这个arguments 存到数据库中, 就需要把Mao转成json格式的字符串
    private Map<String,Object> arguments = new HashMap<>();

    public String getArgumentsJson(){
        ObjectMapper objectMapper = new ObjectMapper();
        try {
            return objectMapper.writeValueAsString(arguments);
        } catch (JsonProcessingException  e) {
            e.printStackTrace();
        }
        return "{}";
    }
    public void setArguments(String argumentsJson){
        //把参数中的argumentsJson 按照JSON格式解析,转成
        //上述的Map 对象
        ObjectMapper objectMapper = new ObjectMapper();
        try {
        this.arguments = objectMapper.readValue(argumentsJson,  new TypeReference<HashMap<String, Object>>() {});
        } catch (JsonProcessingException  e) {
            e.printStackTrace();
        }
    }
    // 在这里针对 arguments, 再提供一组 getter setter , 用来去更方便的获取/设置这里的键值对.
    // 这一组在 java 代码内部使用 (比如测试的时候)

}
