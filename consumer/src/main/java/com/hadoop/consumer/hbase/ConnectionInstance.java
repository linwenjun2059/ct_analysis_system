package com.hadoop.consumer.hbase;

import com.hadoop.consumer.utils.PropertiesUtil;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.hbase.HBaseConfiguration;
import org.apache.hadoop.hbase.client.Connection;
import org.apache.hadoop.hbase.client.ConnectionFactory;

import java.io.IOException;

/**
 * HBase连接单例类
 */
public class ConnectionInstance {
    
    private static Connection connection = null;
    
    static {
        try {
            // 判断连接是否为空或已关闭
            if (connection == null || connection.isClosed()) {
                // 创建HBase配置对象
                Configuration conf = HBaseConfiguration.create();
                
                // 设置ZooKeeper集群地址
                String zkQuorum = PropertiesUtil.getProperty("hbase.zookeeper.quorum");
                conf.set("hbase.zookeeper.quorum", zkQuorum);
                
                // 设置ZooKeeper端口
                String zkPort = PropertiesUtil.getProperty("hbase.zookeeper.property.clientPort");
                conf.set("hbase.zookeeper.property.clientPort", zkPort);
                
                // 设置ZooKeeper的znode父节点
                String znodeParent = PropertiesUtil.getProperty("zookeeper.znode.parent", "/hbase");
                conf.set("zookeeper.znode.parent", znodeParent);
                
                // 创建连接
                connection = ConnectionFactory.createConnection(conf);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    /**
     * 获取HBase连接
     * @return HBase连接对象
     */
    public static Connection getConnection() {
        return connection;
    }
    
    /**
     * 关闭HBase连接
     */
    public static void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}



