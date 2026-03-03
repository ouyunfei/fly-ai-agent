package com.example.mq.common;

import java.io.*;

//下列的逻辑, 不仅仅是Message,其他的Java中的对象, 也是可以通过这样的逻辑进行序列化反序列化的
//如果想让这个对象能够序列化或者反序列化, 需要让这个类能够实现Serializable 接口.
public class BinaryTool {
    //把一个对象序列化成一个字节数组
    public static byte[] toBytes(Object object) throws IOException {
        //这个流对象相当于一个变长的字节组数
        //就可以把object序列化的数据给逐渐的写入到 byteArrayOutputStream 中, 再统一转成byte[]
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        try (ObjectOutputStream objectOutputStream = new ObjectOutputStream(byteArrayOutputStream)) {
            //此处的writeObject就会把该对象进行序列化, 生成的二进制字节数据, 就会写入到
            //ObjectOutputStream中.
            //由于objectOutputStream 又是关联到了ByteArrayOutputStream, 最终结果就写入到ByteArrayOutputStream
            objectOutputStream.writeObject(object);
        }
        //这个操作就是把byteArrayOutputStream 中持有二进制数据取出来, 转成byte[]
        return byteArrayOutputStream.toByteArray();
    }
    //把一个字节数组, 反序列化成一个对象
    public static Object fromBytes(byte[] data) throws IOException, ClassNotFoundException {
        Object object = null;
        ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(data);
        try(ObjectInputStream objectInputStream = new ObjectInputStream(byteArrayInputStream)) {
            //此处的readObject,就是从data这个byte[] 中读取数据并进行反序列化.
            object = objectInputStream.readObject();
        }
        return object;
    }
}
