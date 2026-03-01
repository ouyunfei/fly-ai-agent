package com.example.mq;

import com.example.mq.mqserver.core.Binding;
import com.example.mq.mqserver.core.Exchange;
import com.example.mq.mqserver.core.ExchangeType;
import com.example.mq.mqserver.core.MSGQueue;
import com.example.mq.mqserver.datacenter.DataBaseManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

//加上这个注解之后, 该类就会被识别为单元测试类.
@SpringBootTest
@MapperScan("com.example.mq.mqserver.mapper")
public class DataBaseManagerTests {
    private DataBaseManager dataBaseManager = new DataBaseManager();

    //接下来下面这里需要编写多个方法. 每个方法都是很一个/一组单元测试用例.
    //还需要做一个准备工作. 需要写两个方法, 分别用于 "准备工作" 和 "收尾工作"

    //使用这个方法, 来执行准备工作. 每个用例执行前, 都要调用这个方法.
    @BeforeEach
    public void setUp() {
        //由于在init中, 需要通过context 对象拿到metaMapper对象的实例,
        //所以这里需要手动获取context对象.
        MqApplication.context = SpringApplication.run(MqApplication.class);
        dataBaseManager.init();
    }

    //使用这个方法, 来执行收尾工作. 每个用例执行后, 都要调用这个方法.
    @AfterEach
    public void tearDown() {
        //这里要进行的操作, 就是把数据库给清空--(把数据文件,meta.db 直接删了就行了)
        //注意, 此处不能直接删除, 而需要先关闭上述context对象!!
        //此处的context, 持有了MetaMapper的实例, MetaMapper 实例又打开了meta.db 数据库文件.
        //如果 meta.db 被别人打开, 此时和id删除文件操作是不会成功的(Windows 系统的限制, Linux则没这个问题).
        //另一方面, 获取context 操作, 会占用8080端口. 此处的close也是释放端口.
        MqApplication.context.close();
        dataBaseManager.deleteDB();
    }

    @Test
    public void testInitTable() {
        //由于 init方法, 已经在上面调用过了, 直接在测试用例代码中, 检查当前的数据库状态即可.
        //直接从数据库中. 看数据是否符合预期..
        //查看交换机表, 里面应该有一个数据(匿名的 exchange); 查队列表,没有数据; 查绑定表, 没有数据.
        List<Exchange> exchangeList = dataBaseManager.selectAllExchanges();
        List<MSGQueue> queueList = dataBaseManager.selectAllQueues();
        List<Binding> bindingList = dataBaseManager.selectAllBindings();

        // 直接打印结果, 通过肉眼来检查结果, 固然也可以. 但是不优雅, 不方便.
        // 更好的办法是使用断言.
        // System.out.println(exchangeList.size());
        // assertEquals 判定结果是不是相等.
        // 注意这俩参数的顺序. 虽然比较相等, 谁在前谁在后, 无所谓.
        // 但是assertEquals 方法, 底层会调用 equals 方法, 所以参数的顺序必须正确 第一个形参叫做 expected(预期的), 第二个形参叫做actual(实际的).

        // 断言交换机列表的大小为1，表示初始化后应该有一个默认的匿名交换机
        Assertions.assertEquals(1, exchangeList.size());
        // 断言第一个交换机的名称为空字符串，因为这是默认的匿名交换机
        Assertions.assertEquals("", exchangeList.get(0).getName());
        // 断言第一个交换机的类型为DIRECT，这是默认交换机的类型
        Assertions.assertEquals(ExchangeType.DIRECT, exchangeList.get(0).getType());
        // 断言队列列表的大小为0，表示初始化后还没有创建任何队列
        Assertions.assertEquals(0, queueList.size());
        // 断言绑定列表的大小为0，表示初始化后还没有创建任何绑定关系
        Assertions.assertEquals(0, bindingList.size());
    }

    private Exchange createTestExchange(String exchangeName) {
        Exchange exchange = new Exchange();
        exchange.setName(exchangeName);
        exchange.setType(ExchangeType.FANOUT);
        exchange.setAutoDelete(false);
        exchange.setDurable(true);
        exchange.setArguments("aaa", 1);
        exchange.setArguments("bbb", 2);
        return exchange;
    }

    @Test
    /**
     * 测试插入交换机功能
     * 该方法用于验证insertExchange方法是否能正确地将Exchange对象插入到数据库中，
     * 并且能够通过selectAllExchanges方法正确查询出插入的数据。
     */
    public void testInsertExchange() {
        // 构造一个Exchange对象, 插入到数据库中.查询出来, 看结果是否符合预期.
        Exchange exchange = createTestExchange("testExchange");
        dataBaseManager.insertExchange(exchange);
        // 插入完毕后, 查询结果
        List<Exchange> exchangeList = dataBaseManager.selectAllExchanges();
        // 断言交换机列表的大小为2，表示成功插入了一个新的交换机
        Assertions.assertEquals(2, exchangeList.size());
        // 获取新插入的交换机对象
        Exchange newExchange = exchangeList.get(1);
        // 断言新交换机的名称为"testExchange"
        Assertions.assertEquals("testExchange", newExchange.getName());
        // 断言新交换机的类型为FANOUT
        Assertions.assertEquals(ExchangeType.FANOUT, newExchange.getType());
        // 断言新交换机的autoDelete属性为false
        Assertions.assertEquals(false, newExchange.isAutoDelete());
        // 断言新交换机的durable属性为true
        Assertions.assertEquals(true, newExchange.isDurable());
        // 断言新交换机的arguments中"aaa"的值为1
        Assertions.assertEquals(1, newExchange.getArguments("aaa"));
        // 断言新交换机的arguments中"bbb"的值为2
        Assertions.assertEquals(2, newExchange.getArguments("bbb"));
    }
    @Test
    /**
     * 测试删除交换机功能
     * 该方法用于验证deleteExchange方法是否能正确地根据交换机名称从数据库中删除对应的交换机记录，
     * 并确保删除后数据库中的交换机数量和内容符合预期。
     */
    public void testDeleteExchange() {
        // 先构造一个测试用的交换机对象，并将其插入到数据库中
        Exchange exchange = createTestExchange("testExchange");
        dataBaseManager.insertExchange(exchange);

        // 查询当前数据库中的所有交换机，确认插入成功
        List<Exchange> exchangeList = dataBaseManager.selectAllExchanges();
        Assertions.assertEquals(2, exchangeList.size()); // 预期有两个交换机（默认匿名交换机 + 新插入的交换机）
        Assertions.assertEquals("testExchange", exchangeList.get(1).getName()); // 确认新插入的交换机名称正确

        // 执行删除操作，根据交换机名称删除指定的交换机
        dataBaseManager.deleteExchange("testExchange");

        // 再次查询数据库，验证删除操作是否生效
        exchangeList = dataBaseManager.selectAllExchanges();
        Assertions.assertEquals(1, exchangeList.size()); // 删除后应只剩下一个默认匿名交换机
        Assertions.assertEquals("", exchangeList.get(0).getName()); // 默认匿名交换机的名称应为空字符串
    }

    private MSGQueue createTestQueue(String queueName) {
        MSGQueue queue = new MSGQueue();
        queue.setName(queueName);
        queue.setDurable(true);
        queue.setExclusive(false);
        queue.setAutoDelete(false);
        queue.setArguments("aaa", 1);
        queue.setArguments("bbb", 2);
        return queue;
    }
    /**
     * 测试插入队列功能
     * 该方法用于验证insertQueue方法是否能正确地将MSGQueue对象插入到数据库中，
     * 并且能够通过selectAllQueues方法正确查询出插入的数据。
     */
    @Test
    public void testInsertQueue() {
        // 创建一个测试用的队列对象
        MSGQueue queue = createTestQueue("testQueue");
        dataBaseManager.insertQueue(queue);
        List<MSGQueue> queueList = dataBaseManager.selectAllQueues();
        Assertions.assertEquals(1, queueList.size());
        MSGQueue newQueue = queueList.get(0);
        Assertions.assertEquals("testQueue", newQueue.getName());
        Assertions.assertEquals(true, newQueue.isDurable());
        Assertions.assertEquals(false, newQueue.isExclusive());
        Assertions.assertEquals(false, newQueue.isAutoDelete());
        Assertions.assertEquals(1, newQueue.getArguments("aaa"));
        Assertions.assertEquals(2, newQueue.getArguments("bbb"));
    }
    public void testDeleteQueue() {
        MSGQueue queue = createTestQueue("testQueue");
        dataBaseManager.insertQueue(queue);

        List<MSGQueue> queueList = dataBaseManager.selectAllQueues();
        Assertions.assertEquals(1, queueList.size());

        dataBaseManager.deleteQueue("testQueue");
        queueList = dataBaseManager.selectAllQueues();
        Assertions.assertEquals(0, queueList.size());
    }

    public Binding createTestBinding(String exchangeName, String queueName) {
        Binding binding = new Binding();
        binding.setExchangeName(exchangeName);
        binding.setQueueName(queueName);
        binding.setBindingKey("testBindingKey");
        return binding;
    }
    /**
     * 测试插入绑定功能
     * 该方法用于验证insertBinding方法是否能正确地将Binding对象插入到数据库中，
     * 并且能够通过selectAllBindings方法正确查询出插入的数据。
     */
    @Test
    public void testInsertBinding() {
        // 创建一个测试用的绑定对象
        Binding binding = createTestBinding("testExchange", "testQueue");
        // 将绑定对象插入到数据库中
        dataBaseManager.insertBinding(binding);

        // 查询当前数据库中的所有绑定，确认插入成功
        List<Binding> bindingList = dataBaseManager.selectAllBindings();
        // 断言绑定列表的大小为1，表示成功插入了一个新的绑定
        Assertions.assertEquals(1, bindingList.size());
        // 断言第一个绑定的交换机名称为"testExchange"
        Assertions.assertEquals("testExchange", bindingList.get(0).getExchangeName());
        // 断言第一个绑定的队列名称为"testQueue"
        Assertions.assertEquals("testQueue", bindingList.get(0).getQueueName());
        // 断言第一个绑定的绑定键为"testBindingKey"
        Assertions.assertEquals("testBindingKey", bindingList.get(0).getBindingKey());
    }

    /**
     * 测试删除绑定功能
     * 该方法用于验证deleteBinding方法是否能正确地根据绑定对象从数据库中删除对应的绑定记录，
     * 并确保删除后数据库中的绑定数量和内容符合预期。
     */
    @Test
    public void testDeleteBinding() {
        // 先构造一个测试用的绑定对象，并将其插入到数据库中
        Binding binding = createTestBinding("testExchange", "testQueue");
        dataBaseManager.insertBinding(binding);

        // 查询当前数据库中的所有绑定，确认插入成功
        List<Binding> bindingList = dataBaseManager.selectAllBindings();
        Assertions.assertEquals(1, bindingList.size()); // 预期有一个绑定

        // 构造一个相同的绑定对象用于删除操作
        Binding toDeleteBinding = createTestBinding("testExchange", "testQueue");
        // 执行删除操作
        dataBaseManager.deleteBinding(toDeleteBinding);

        // 再次查询数据库，验证删除操作是否生效
        bindingList = dataBaseManager.selectAllBindings();
        Assertions.assertEquals(0, bindingList.size()); // 删除后应没有任何绑定
    }

}

