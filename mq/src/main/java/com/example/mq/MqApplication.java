package com.example.mq;

import com.example.mq.mqserver.mapper.MetaMapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.ConfigurableBootstrapContext;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication()
@MapperScan("com.example.mq.mqserver.mapper")
public class MqApplication {

    public static ConfigurableApplicationContext context;
    public static void main(String[] args) {
        context = SpringApplication.run(MqApplication.class, args);
        Object object = context.getBean(MetaMapper.class);
        System.out.println(object);
    }

}
