package com.example.mq.mqserver;

import com.example.mq.common.Consumer;
import com.example.mq.common.MqException;
import com.example.mq.mqserver.core.*;
import com.example.mq.mqserver.datacenter.DiskDataCenter;
import com.example.mq.mqserver.datacenter.MemoryDataCenter;
import lombok.Getter;
import lombok.Setter;

import java.io.IOException;
import java.rmi.server.ExportException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/*
 *通过这个类, 来表示,虚拟主机
 * 每个虚拟主机下面都管理着自己的, 交换机,队列, 绑定, 消息, 数据.
 * 同时提供api 给其他模块进行调用.
 * 针对virtualHost这个类. 作为业务逻辑的整合者, 就需要对与代码中抛出的异常进行处理了
 */
@Getter
@Setter
public class VirtualHost {
    private String virtualHostName;
    private MemoryDataCenter memoryDataCenter = new MemoryDataCenter();
    private DiskDataCenter diskDataCenter = new DiskDataCenter();
    private Router router = new Router();
   private ConsumerManager consumerManager = new ConsumerManager(this);

    //操作交换机的锁对象
    private final Object exchangeLocker = new Object();
    //操作队列的锁对象
    private final Object queueLocker = new Object();

    public VirtualHost(String name) {
        this.virtualHostName = name;

        // 对于MemoryDataCenter 来说, 不需要额外的初始化操作的. 只要对象new 出来就行了
        // 但是, 针对DiskDataCenter来说, 则需要进行初始化操作. 建库建表和初始数据的设定.
        diskDataCenter.init();

        //另外还需要针对硬盘的数据, 进行恢复导内存中.
        try{
            memoryDataCenter.recovery(diskDataCenter);
        }catch (IOException | MqException | ClassNotFoundException e) {
            e.printStackTrace();
            System.out.println("[VirtualHost]恢复数据失败");
        }
    }

    // 创建交换机
    // 如果交换机不存在, 就创建. 如果存在, 直接返回
    // 返回值是 boolean. 创建成功, 返回true. 失败返回 false
    public boolean exchangeDeclare(String exchangeName, ExchangeType exchangeType, boolean durable, boolean autoDelete,
                                   Map<String, Object> arguments) {
        // 把交换机的名字, 加上虚拟主机作为前缀.
        exchangeName = virtualHostName + exchangeName;
        try {
            synchronized(exchangeLocker) {
                // 1. 判定该交换机是否已经存在. 直接通过内存查询
                Exchange existsExchange = memoryDataCenter.getExchange(exchangeName);
                if(existsExchange != null) {
                    // 该交换机已经存在!
                    System.out.println("[VirtualHost] 交换机已经存在! exchangeName=" + exchangeName);
                    return true;
                }
                //2. 真正创建交换机. 先构造 Exchange 对象
                Exchange exchange = new Exchange();
                exchange.setName(exchangeName);
                exchange.setType(exchangeType);
                exchange.setDurable(durable);
                exchange.setAutoDelete(autoDelete);
                exchange.setArguments(arguments);
                //3. 把交换机对象写入硬盘
                if(durable) {
                    diskDataCenter.insertExchange(exchange);
                }
                //4. 把交换机对象写入内存
                memoryDataCenter.insertExchange(exchange);
                System.out.println("[VirtualHost] 交换机创建完成! exchangeName=" + exchangeName);
                //上述逻辑, 先写硬盘, 后写内存. 目的就是因为硬盘容易写失败. 如果硬盘写失败了, 内存就不写了.
                // 要是先写内存, 内存写成功了, 硬盘写失败了,还需要把内存的数据再给删除. 就比较麻烦了.
            }
            return true;
        }catch (Exception e) {
            System.out.println("[VirtualHost] 交换机创建失败! exchangeName= " + exchangeName);
            e.printStackTrace();
            return false;
        }
    }

    // 删除交换机
    public boolean exchangeDelete(String exchangeName){
        // 将交换机名称加上虚拟主机名前缀，确保不同虚拟主机下的交换机名称隔离
        exchangeName = virtualHostName + exchangeName;
        try {
            synchronized(exchangeLocker) {
                //1. 先找到对应的交换机.
                Exchange toDelete = memoryDataCenter.getExchange(exchangeName);
                if(toDelete == null) {
                    throw new MqException(("[VirtualHost] 交换机不存在无法删除"));
                }
                //2. 删除硬盘上的数据
                if(toDelete.isDurable()) {
                    diskDataCenter.deleteExchange(exchangeName);
                }
                //3. s删除内存中的交换机数据
                memoryDataCenter.deleteExchange(exchangeName);
                System.out.println("[VirtualHost] 交换机删除成功! exchangeName=" + exchangeName);
            }
            return true;
        }catch(Exception e) {
            System.out.println("[VirtualHost] 删除交换机失败! exchangeName=" + exchangeName);
            e.printStackTrace();
            return false;
        }
    }

    //创建队列
    public boolean queueDeclare(String queueName, boolean durable, boolean exclusive, boolean autoDelete,
                                Map<String, Object> arguments) {
        //把队列的名字, 给拼接上虚拟主机的名字.
        queueName = virtualHostName + queueName;
        try {
            synchronized(queueLocker) {
                //1. 判断队列是否存在
                MSGQueue existsQueue = memoryDataCenter.getQueue(queueName);
                if(existsQueue != null) {
                    //队列已经存在
                    System.out.println("[VirtualHost] 队列已经存在! queueName=" + queueName);
                    return true;
                }
                //2. 创建队列对象
                MSGQueue queue = new MSGQueue();
                queue.setName(queueName);
                queue.setDurable(durable);
                queue.setExclusive(exclusive);
                queue.setAutoDelete(autoDelete);
                queue.setArguments(arguments);
                //3. 写硬盘
                if(durable) {
                    diskDataCenter.insertQueue(queue);
                }
                //4. 写内存
                memoryDataCenter.insertQueue(queue);
                System.out.println("[VirtualHost] 队列创建成功! queueName=" + queueName);
                return true;
            }
        }catch (Exception e) {
            System.out.println("[VirtualHost] 队列创建失败! queueName=" + queueName);
            e.printStackTrace();
            return false;
        }
    }

    //删除队列
    public boolean queueDelete(String queueName) {
        //把队列的名字, 给拼接上虚拟主机的名字.
        queueName = virtualHostName + queueName;
        try{
            synchronized(queueLocker) {
                //1. 根据队列名字, 查询下当前的队列对象
                MSGQueue queue = memoryDataCenter.getQueue(queueName);
                if(queue == null) {
                    throw new MqException("[VirtualHost] 队列不存在, 无法删除! queueName=" + queueName);
                }
                //2. 删除硬盘上的数据
                if(queue.isDurable()) {
                    diskDataCenter.deleteQueue(queueName);
                }
                //3. 删除内存中的数据
                memoryDataCenter.deleteQueue(queueName);
                System.out.println("[VirtualHost] 队列删除成功! queueName=" + queueName);
            }
            return true;
        }catch(Exception e) {
            System.out.println("[VirtualHost] 删除队列失败! queueName=" + queueName);
            e.printStackTrace();
            return false;
        }
    }

    //绑定队列和交换机
    public boolean queueBind(String queueName, String exchangeName, String bindingKey) {
        queueName = virtualHostName + queueName;
        exchangeName = virtualHostName + exchangeName;
        try {
            synchronized(exchangeLocker) {
                synchronized (queueLocker) {
                    //1. 判定当前的绑定是否已经存在.
                    Binding existsBinding = memoryDataCenter.getBinding(exchangeName, queueName);
                    if(existsBinding != null) {
                        throw new MqException("[VirtualHost] 绑定已经存在, 无法重复绑定! exchangeName="
                                + exchangeName + ", queueName=" + queueName);
                    }
                    //2.验证bindingKey 是否合法.
                    if(!router.checkBindingKey(bindingKey)) {
                        throw new MqException("[VirtualHost] bindingKey 非法! bindingKey=" + bindingKey);
                    }
                    //3. 创建 Binding 对象
                    Binding binding = new Binding();
                    binding.setExchangeName(exchangeName);
                    binding.setQueueName(queueName);
                    binding.setBindingKey(bindingKey);
                    //4. 获取一下对应的交换机和队列. 如果交换机或者队列不存在, 这样的绑定也是无法创建的.
                    MSGQueue queue = memoryDataCenter.getQueue(queueName);
                    if(queue == null) {
                        throw new MqException("[VirtualHost] 队列不存在, 绑定失败! queueName=" + queueName);
                    }
                    Exchange exchange = memoryDataCenter.getExchange(exchangeName);
                    if(exchange == null) {
                        throw new MqException("[VirtualHost] 交换机不存在, 绑定失败! exchangeName=" + exchangeName);
                    }
                    //5. 先写硬盘
                    if(queue.isDurable() && exchange.isDurable()) {
                        diskDataCenter.insertBinding(binding);
                    }
                    //6. 再写内存
                    memoryDataCenter.insertBinding(binding);

                }
            }
            System.out.println("[VirtualHost] 绑定成功! exchangeName=" + exchangeName + ", queueName=" + queueName);
            return true;
        }catch(Exception e) {
            System.out.println("[VirtualHost] 绑定失败! exchangeName=" + exchangeName + ", queueName=" + queueName);
            e.printStackTrace();
            return false;
        }
    }
    //删除队列和交换机的绑定
    public boolean queueUnbind(String queueName, String exchangeName) {
        queueName = virtualHostName + queueName;
        exchangeName = virtualHostName + exchangeName;
        try {
            synchronized (exchangeLocker) {
                synchronized (queueLocker) {
                    //1. 获取binding 看是否已经存在!
                    Binding binding = memoryDataCenter.getBinding(exchangeName, queueName);
                    if(binding == null) {
                        throw new MqException("[VirtualHost] 绑定不存在, 删除失败! exchangeName=" + exchangeName + ", queueName=" + queueName);
                    }
                    //2. 无论绑定是否持久化了, 都尝试从硬盘删一下. 就算不存在, 这个删除也无副作用
                    diskDataCenter.deleteBinding(binding);
                    //3. 删除内存数据
                    memoryDataCenter.deleteBinding(binding);
                }
            }
            return true;
        }catch(Exception e) {
            System.out.println("[VirtualHost] 删除绑定失败! exchangeName=" + exchangeName + ", queueName=" + queueName);
            e.printStackTrace();
            return false;
        }
    }

    //发送消息到指定的交换机/队列中
    public boolean basicPublish(String exchangeName, String routingKey, BasicProperties basicProperties,byte[] body) {
        try{
            //1. 转化交换机的名字
            exchangeName = virtualHostName + exchangeName;
            //2. 检查routingKey 是否合法
            if(!router.checkBindingKey(routingKey)) {
                throw new MqException("[VirtualHost] routingKey 非法! routingKey=" + routingKey);
            }
            //3. 查找交换机对象
            Exchange exchange = memoryDataCenter.getExchange(exchangeName);
            if(exchange == null) {
                throw new MqException("[VirtualHost] 交换机不存在, 发送消息失败! exchangeName=" + exchangeName);
            }
            //4. 判定交换机的类型
            if(exchange.getType() == ExchangeType.DIRECT) {
                //按照直接交换机的方式来转发消息
                //以routingKey 作为队列的名字, 直接把消息写入指定的队列中
                //此时, 可以无视绑定关系.
                String queueName = virtualHostName + routingKey;
                //5. 构造消息对象
                Message message = Message.createMessageWithId(routingKey, basicProperties, body);
                //6. 查找该队列的名对应的对象
                MSGQueue queue = memoryDataCenter.getQueue(queueName);
                if(queue == null) {
                    throw new MqException("[VirtualHost] 队列不存在, 发送消息失败! queueName=" + queueName);
                }
                //7. 队列存在, 直接给队列中写入消息
                sendMessage(queue, message);
            }else{
                //按照fanout 和topic 交换机方式来转发消息
                //5. 找到该交换机关联的所有绑定, 并遍历这些绑定对象
                ConcurrentHashMap<String, Binding> bindings = memoryDataCenter.getBindings(exchangeName);
                for(Map.Entry<String, Binding> entry : bindings.entrySet()) {
                    //1) 获取到绑定对象, 判定对应的队列是否存在
                    Binding binding = entry.getValue();
                    MSGQueue queue = memoryDataCenter.getQueue(binding.getQueueName());
                    if(queue == null){
                        //此处咱们就抛出异常了. 可能此处有多个这样的队列
                        //希望不要因为一个队列的失败, 影响到其他队列的消息的传送
                        System.out.println("[VirtualHost] 队列不存在, 忽略该队列! queueName=" + binding.getQueueName());
                        continue;
                    }
                    //2) 构造消息对象
                    Message message = Message.createMessageWithId(routingKey, basicProperties, body);
                    //3) 判定这个消息是否能转发给该队列
                    // 如果是fanout, 所有绑定的队列都要转发.
                    // 如果是topic, 则需要判断routingKey 是否和绑定的routingKey 匹配
                    if(!router.route(exchange.getType(), binding, message));{
                        continue;
                    }
                    //4) 如果能转发, 则给该队列中写入消息
                    //sendMessage(queue, message);
                }
            }
            return true;
        }catch (Exception e){
            System.out.println("[VirtualHost] 发送消息失败! exchangeName=" + exchangeName + ", routingKey=" + routingKey);
            e.printStackTrace();
            return false;
        }
    }

    private void sendMessage(MSGQueue queue, Message message) throws IOException, MqException, InterruptedException {
        // 此处发送消息, 就是把消息写入到 硬盘 和 内存 上.
        int deliverMode = message.getDeliverMode();
        // deliverMode 为 1 , 不持久化. deliverMode 为 2 表示持久化.
        if (deliverMode == 2) {
            diskDataCenter.sendMessage(queue, message);
        }
        // 写入内存
        memoryDataCenter.sendMessage(queue, message);

        // 此处还需要补充一个逻辑, 通知消费者可以消费消息了.
        consumerManager.notifyConsume(queue.getName());

    }
    // 订阅消息.
    // 添加一个队列的订阅者, 当队列收到消息之后, 就要把消息推送给对应的订阅者.
    // consumerTag: 消费者的身份标识
    // autoAck: 消息被消费完成后, 应答的方式. 为 true 自动应答. 为 false 手动应答.
    // consumer: 是一个回调函数. 此处类型设定成函数式接口. 这样后续调用 basicConsume 并且传实参的时候, 就可以写作 lambda 样子了.
    public boolean basicConsume(String consumerTag, String queueName, boolean autoAck, Consumer consumer) {
        // 构造一个 ConsumerEnv 对象, 把这个对应的队列找到, 再把这个 Consumer 对象添加到该队列中.
        queueName = virtualHostName + queueName;
        try {
            consumerManager.addConsumer(consumerTag, queueName, autoAck, consumer);
            System.out.println("[VirtualHost] basicConsume 成功! queueName=" + queueName);
            return true;
        } catch (Exception e) {
            System.out.println("[VirtualHost] basicConsume 失败! queueName=" + queueName);
            e.printStackTrace();
            return false;
        }
    }

    public boolean basicAck(String queueName, String messageId) {
        queueName = virtualHostName + queueName;
        try{
            //1. 获取到消息和队列
            Message message = memoryDataCenter.getMessage(messageId);
            if(message == null) {
                throw new MqException("[VirtualHost] 要确认的消息不存在! meesageId=" + messageId);
            }
            MSGQueue queue = memoryDataCenter.getQueue(queueName);
            if(queue == null) {
                throw new MqException("[VirtualHost] 队列不存在! queueName=" + queueName);
            }
            //2. 删除硬盘上的数据
            if(message.getDeliverMode() == 2) {
                diskDataCenter.deleteMessage(queue,message);
            }
            //3. 删除消息中心的中的数据
            memoryDataCenter.removeMessage(messageId);
            //4. 删除待确认的集合中的数据
            memoryDataCenter.removeMessageWaitAck(queueName, messageId);
            System.out.println("[VirtualHost] basicAck 成功! 消息被确认成功 queueName=" + queueName
                    + "messageId=" + messageId);
            return true;
        }catch(Exception e) {
            System.out.println("[VirtualHost] basicAck 失败! 消息确认失败! queueName=" + queueName
            + "messageId=" + messageId);
            e.printStackTrace();
            return false;
        }
    }
}

