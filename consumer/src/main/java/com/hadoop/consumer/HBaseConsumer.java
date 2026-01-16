package com.hadoop.consumer;

import com.hadoop.consumer.hbase.HBaseUtil;
import com.hadoop.consumer.utils.PropertiesUtil;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;

import java.time.Duration;
import java.util.Collections;
import java.util.Properties;

/**
 * HBase消费者
 * 从Kafka中消费数据并存储到HBase
 */
public class HBaseConsumer {
    
    public static void main(String[] args) {
        // 初始化HBase工具类
        HBaseUtil hBaseUtil = new HBaseUtil();
        
        try {
            // 获取配置信息
            String namespace = PropertiesUtil.getProperty("hbase.namespace");
            String tableName = PropertiesUtil.getProperty("hbase.table.name");
            String columnFamily = PropertiesUtil.getProperty("hbase.column.family");
            
            // 初始化命名空间和表
            System.out.println("开始初始化HBase命名空间和表...");
            hBaseUtil.initNamespaceAndTable(namespace, tableName, columnFamily);
            System.out.println("HBase初始化完成！");
            
            // 创建Kafka消费者
            KafkaConsumer<String, String> consumer = createKafkaConsumer();
            
            // 订阅主题
            String topic = PropertiesUtil.getProperty("kafka.topic");
            consumer.subscribe(Collections.singletonList(topic));
            
            System.out.println("开始消费Kafka数据...");
            System.out.println("订阅主题: " + topic);
            
            // 持续消费数据
            while (true) {
                // 拉取数据
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(100));
                
                // 处理每条记录
                for (ConsumerRecord<String, String> record : records) {
                    String value = record.value();
                    System.out.println("消费到数据: " + value);
                    
                    // 解析数据并存储到HBase
                    parseAndSave(hBaseUtil, namespace, tableName, columnFamily, value);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try {
                hBaseUtil.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
    
    /**
     * 创建Kafka消费者
     * @return Kafka消费者对象
     */
    private static KafkaConsumer<String, String> createKafkaConsumer() {
        Properties props = new Properties();
        
        // Kafka集群地址
        props.put("bootstrap.servers", PropertiesUtil.getProperty("kafka.bootstrap.servers"));
        
        // 消费者组ID
        props.put("group.id", PropertiesUtil.getProperty("kafka.group.id"));
        
        // 自动提交偏移量
        props.put("enable.auto.commit", PropertiesUtil.getProperty("kafka.enable.auto.commit", "true"));
        
        // 自动提交间隔
        props.put("auto.commit.interval.ms", PropertiesUtil.getProperty("kafka.auto.commit.interval.ms", "1000"));
        
        // 从最早的消息开始消费
        props.put("auto.offset.reset", PropertiesUtil.getProperty("kafka.auto.offset.reset", "earliest"));
        
        // 键的反序列化器
        props.put("key.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
        
        // 值的反序列化器
        props.put("value.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
        
        return new KafkaConsumer<>(props);
    }
    
    /**
     * 解析数据并保存到HBase
     * 数据格式示例：18688888888,15999999999,2021-10-23 10:30:00,0800
     * 字段说明：主叫号码,被叫号码,通话时间,通话时长
     * 
     * @param hBaseUtil HBase工具对象
     * @param namespace 命名空间
     * @param tableName 表名
     * @param columnFamily 列族
     * @param data 数据
     */
    private static void parseAndSave(HBaseUtil hBaseUtil, String namespace, 
                                     String tableName, String columnFamily, String data) {
        try {
            // 分割数据
            String[] fields = data.split(",");
            
            if (fields.length < 4) {
                System.out.println("数据格式错误: " + data);
                return;
            }
            
            // 提取字段
            String caller = fields[0].trim();           // 主叫号码
            String callee = fields[1].trim();           // 被叫号码
            String callTime = fields[2].trim();         // 通话时间
            String duration = fields[3].trim();         // 通话时长
            
            // 构建RowKey
            // RowKey设计：主叫号码_通话时间戳（使用Long.MAX_VALUE - timestamp实现倒序）
            String timestamp = callTime.replaceAll("[^0-9]", "");
            long ts = Long.parseLong(timestamp);
            String reverseTimestamp = String.valueOf(Long.MAX_VALUE - ts);
            String rowKey = caller + "_" + reverseTimestamp;
            
            // 准备列名和值
            String[] columns = {"caller", "callee", "call_time", "duration"};
            String[] values = {caller, callee, callTime, duration};
            
            // 保存到HBase
            hBaseUtil.insertData(namespace, tableName, rowKey, columnFamily, columns, values);
            
            System.out.println("数据已保存到HBase: " + rowKey);
            
        } catch (Exception e) {
            System.out.println("保存数据失败: " + data);
            e.printStackTrace();
        }
    }
}



