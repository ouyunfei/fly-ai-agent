package com.example.mq.mqserver.datacenter;

import com.example.mq.MqApplication;
import com.example.mq.mqserver.core.Binding;
import com.example.mq.mqserver.core.Binding;
import com.example.mq.mqserver.core.Exchange;
import com.example.mq.mqserver.core.ExchangeType;
import com.example.mq.mqserver.core.MSGQueue;
import com.example.mq.mqserver.mapper.MetaMapper;
import java.io.File;
import java.util.List;

public class DataBaseManager {
    //由于 DataBaseManager 不是一个Bean
    //需要手动来获取实例
    private MetaMapper metaMapper;

    public void init(){
        metaMapper = MqApplication.context.getBean(MetaMapper.class);
        //构造数据库
        if(!checkDBExists()) {
            //数据库不存在, 就进行建库建表操作
            //先创建一个 data目录
            File dataDir = new File("./data");
            dataDir.mkdirs();
            //创建数据表
            createTable();
            //插入默认数据
            createDefaultData();
            System.out.println("[DataBaseManager] 数据库初始化完成!");
        }else{
            // 数据库存在啥也不用做就行了
            System.out.println("[DataBaseManager] 数据库已存在!");
        }
    }
    /**
     * 删除数据库文件和数据目录的方法
     * 该方法会尝试删除指定的数据库文件和数据目录
     */
    public static void deleteDB(){
        // 创建数据库文件对象，路径为 ./data/meta.db
        File file = new File("./data/meta.db");
        // 尝试删除数据库文件
        boolean ret = file.delete();
        // 根据删除结果输出相应日志
        if(ret){
            System.out.println("[DataBaseManager] 删除数据库文件成功!");
        }else{
            System.out.println("[DataBaseManager] 删除数据库文件失败!");
        }
        
        // 创建数据目录对象，路径为 ./data
        File dataDir = new File("./data");
        // 尝试删除数据目录（注意：目录必须为空才能删除成功）
        ret = dataDir.delete();
        // 根据删除结果输出相应日志
        if(ret){
            System.out.println("[DataBaseManager] 删除数据目录成功!");
        }else{
            System.out.println("[DataBaseManager] 删除数据目录失败!");
        }
    }

    private boolean checkDBExists() {
        File file = new File("./data/meta.db");
        if (file.exists()) {
            return true;
        }
        return false;
    }

    //这个方法用来建表.
    //建库操作并不需要手动执行.(不需要手动创建 meta.db 文件)
    //首次执行这里的数据库擦操作的时候, 就会自动的创建出meta.db 文件(MyBatis 帮我们完成)
    private void createTable() {
        metaMapper.createExchangeTable();
        metaMapper.createQueueTable();
        metaMapper.createBindingTable();
        System.out.println("[DataBaseManager] 创建表完成!");
    }

    //给数据库表中, 添加默认的数据
    //此处主要是添加一个默认的交换机.
    //RabbitMQ 里有一个这样的设定: 带有一个 匿名 的交换机,类型是DIRECT.
    private void createDefaultData() {
        //构造一个默认的交换机.
        Exchange exchange = new Exchange();
        exchange.setName("");
        exchange.setType(ExchangeType.DIRECT);
        exchange.setDurable(true);
        exchange.setAutoDelete(false);
        metaMapper.insertExchange(exchange);
        System.out.println("[DataBaseManager] 添加默认数据完成!");
    }
    public void insertExchange(Exchange exchange) {
        metaMapper.insertExchange(exchange);
    }

    public List<Exchange> selectAllExchanges(){
        return metaMapper.selectAllExchanges();
    }

    public void deleteExchange(String exchangeName) {
        metaMapper.deleteExchange(exchangeName);
    }

    public void insertQueue(MSGQueue queue) {
        metaMapper.insertQueue(queue);
    }

    public List<MSGQueue> selectAllQueues() {
        return metaMapper.selectAllQueues();
    }

    public void deleteQueue(String queueName) {
        metaMapper.deleteQueue(queueName);
    }

    public void insertBinding(Binding binding) {
        metaMapper.insertBinding(binding);
    }

    public List<Binding> selectAllBindings() {
        return metaMapper.selectAllBindings(); // Changed from selectAllBindings to selectAllBindings
    }

    public void deleteBinding(Binding binding) {
        metaMapper.deleteBinding(binding);
    }
}
