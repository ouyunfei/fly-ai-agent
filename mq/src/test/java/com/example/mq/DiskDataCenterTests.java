package com.example.mq;

import com.example.mq.mqserver.datacenter.DataBaseManager;
import com.example.mq.mqserver.datacenter.DiskDataCenter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.SpringApplication;

import javax.swing.*;
import java.io.File;

public class DiskDataCenterTests {

    private DiskDataCenter diskDataCenter = new DiskDataCenter();

    // 测试数据
    @BeforeEach
    public void setUp() {
        MqApplication.context = SpringApplication.run(MqApplication.class);
        diskDataCenter.init();
    }

    //每个测试用例执行后的收尾工作
    //清理测试数据,删除数据库文件

    @AfterEach
    public void tearDown() {
        if(MqApplication.context != null) {
            MqApplication.context.close();
        }

        DataBaseManager.deleteDB();
        // 删除测试数据目录
        deleteTestDataDirectory();


    }
    /**
     * 辅助方法：删除测试数据目录
     */
    private void deleteTestDataDirectory() {
        File dataDir = new File("./data");
        deleteDirectory(dataDir);
    }

    /**
     * 辅助方法：递归删除目录
     */
    private void deleteDirectory(File dir) {
        if (dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        deleteDirectory(file);
                    } else {
                        file.delete();
                    }
                }
            }
            dir.delete();
        }
    }
}
