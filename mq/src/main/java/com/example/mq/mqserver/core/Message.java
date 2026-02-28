package com.example.mq.mqserver.core;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Arrays;
import java.util.UUID;

/**
 * 消息
 *注意: 此处的 Message 对象, 是需要能够在网络上传输, 并且也需要能写入到文件中
 * 此时的 Message 继承了 Serializable 接口
 * 继承Serializable接口, 使其可序列化
 * 此处使用标准库 自带的 序列化/反序列化 操作
 * @author xueyuan
 */
public class Message implements Serializable {
    //这两个属性是Message最核心的部分.
    private BasicProperties basicProperties = new BasicProperties();
    private byte[] body;

    //下面的属性则是辅助用的属性
    //Message 后续回存储到文件中(如果持久化的话).
    //一个文件会存储很多的消息. 如何找到某个消息, 在文件的具体位置呢?
    //使用下列的两个偏移量来进行表示.[文件偏移量, 文件偏移量 + 消息长度]
    //这俩属性并不需要被序列化保存到文件中~~ 此时消息一旦被写入文件之后, 所在的位置就固定了. 并不需要单独存储
    //这俩属性存在的目的, 主要是为了让内存中的Message对象, 能够快速找到对应的硬盘上的Message的位置.
    private  transient long offsetBeg = 0; //消息数据的开头距离文件开头的位置偏移(字节)
    private  transient long offsetEnd = 0; //消息数据的结尾距离文件开头的位置偏移(字节)

    //使用这个属性表示该消息在文件中是否是有效消息(针对文件中的消息, 如果删除, 使用逻辑删除的方式)
    //0x1表示有效. 0x0表示无效
    private byte isValid = 0x1;

    //创建一个工厂方法, 让工厂方法帮我们封装一下创建Message 对象的过程.
    //这个方法中创建的 Message对象, 会自动生成唯一的MessageId
    //万一 routingKey 和 basicProperties里的routingKey起冲突, 以外面的为主

    public static Message createMessageWithId(String routingKey, BasicProperties basicProperties, byte[] body){
        Message message = new Message();
        if(basicProperties != null){
            message.setBasicProperties(basicProperties);
        }
        //此处生成的 MessageId 以M- 作为前缀.
        message.setMessageId("M-" + UUID.randomUUID());
        message.setRoutingKey(routingKey);
        message.body = body;
        return message;
    }

    public String getMessageId() {
        return basicProperties.getMessageId();
    }

    public void setMessageId(String messageId) {
        basicProperties.setMessageId(messageId);
    }

    public String getRoutingKey() {
        return basicProperties.getRoutingKey();
    }

    public void setRoutingKey(String routingKey) {
        basicProperties.setRoutingKey(routingKey);
    }

    public int getDeliverMode() {
        return basicProperties.getDeliverMode();
    }

    public void setDeliverMode(int mode) {
        basicProperties.setDeliverMode(mode);
    }

    public BasicProperties getBasicProperties() {
        return basicProperties;
    }

    public void setBasicProperties(BasicProperties basicProperties) {
        this.basicProperties = basicProperties;
    }

    public byte[] getBody() {
        return body;
    }

    public void setBody(byte[] body) {
        this.body = body;
    }

    public long getOffsetBeg() {
        return offsetBeg;
    }

    public void setOffsetBeg(long offsetBeg) {
        this.offsetBeg = offsetBeg;
    }

    public long getOffsetEnd() {
        return offsetEnd;
    }

    public void setOffsetEnd(long offsetEnd) {
        this.offsetEnd = offsetEnd;
    }

    public byte getIsValid() {
        return isValid;
    }

    public void setIsValid(byte isValid) {
        this.isValid = isValid;
    }

    @Override
    public String toString() {
        return "Message{" +
                "basicProperties=" + basicProperties +
                ", body=" + Arrays.toString(body) +
                ", offsetBeg=" + offsetBeg +
                ", offsetEnd=" + offsetEnd +
                ", isValid=" + isValid +
                '}';
    }
}
