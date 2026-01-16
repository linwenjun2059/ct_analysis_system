package com.hadoop.consumer;

import com.hadoop.consumer.hbase.HBaseUtil;
import com.hadoop.consumer.model.CallRecord;
import com.hadoop.consumer.model.SmsRecord;
import com.hadoop.consumer.model.UserBehavior;
import com.hadoop.consumer.utils.PropertiesUtil;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;

import java.time.Duration;
import java.util.Collections;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 电信数据消费者
 * 从Kafka消费三种类型的数据并存储到HBase
 */
public class TelecomDataConsumer {
    
    private static final String NAMESPACE = "telecom";
    private static final String COLUMN_FAMILY = "info";
    
    public static void main(String[] args) {
        // 初始化HBase工具类
        HBaseUtil hBaseUtil = new HBaseUtil();
        
        try {
            // 初始化HBase表结构
            System.out.println("========== 开始初始化HBase表结构 ==========");
            initHBaseTables(hBaseUtil);
            System.out.println("========== HBase表初始化完成 ==========\n");
            
            // 创建线程池（3个消费线程 + 1个定期刷新线程）
            ExecutorService executor = Executors.newFixedThreadPool(4);
            
            // 启动三个消费线程，分别处理三种数据
            executor.submit(() -> consumeCallRecords(hBaseUtil));
            executor.submit(() -> consumeSmsRecords(hBaseUtil));
            executor.submit(() -> consumeUserBehavior(hBaseUtil));
            
            // 启动定期刷新线程，确保数据及时写入
            executor.submit(() -> periodicFlush(hBaseUtil));
            
            System.out.println("========== 所有消费者已启动 ==========");
            System.out.println("【性能优化】使用批量写入模式，每100条或5秒自动提交");
            System.out.println("按 Ctrl+C 停止程序\n");
            
            // 添加shutdown hook，确保程序退出时刷新数据
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\n程序即将退出，正在刷新所有缓存数据...");
                try {
                    hBaseUtil.close();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }));
            
            // 保持主线程运行
            Thread.currentThread().join();
            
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
     * 定期刷新线程，每10秒刷新一次缓存
     */
    private static void periodicFlush(HBaseUtil hBaseUtil) {
        System.out.println("[定期刷新线程] 启动，每10秒刷新一次缓存");
        while (true) {
            try {
                Thread.sleep(10000); // 每10秒执行一次
                hBaseUtil.flushAll();
            } catch (InterruptedException e) {
                System.out.println("[定期刷新线程] 被中断");
                break;
            } catch (Exception e) {
                System.err.println("[定期刷新线程] 错误: " + e.getMessage());
            }
        }
    }
    
    /**
     * 初始化HBase表
     */
    private static void initHBaseTables(HBaseUtil hBaseUtil) throws Exception {
        // 创建通话记录表
        hBaseUtil.initNamespaceAndTable(NAMESPACE, "call_records", COLUMN_FAMILY);
        
        // 创建短信记录表
        hBaseUtil.initNamespaceAndTable(NAMESPACE, "sms_records", COLUMN_FAMILY);
        
        // 创建用户行为表
        hBaseUtil.initNamespaceAndTable(NAMESPACE, "user_behavior", COLUMN_FAMILY);
    }
    
    /**
     * 消费通话记录
     */
    private static void consumeCallRecords(HBaseUtil hBaseUtil) {
        String topic = PropertiesUtil.getProperty("kafka.topic.call", "telecom-call");
        System.out.println("[通话记录消费者] 启动，订阅主题: " + topic);
        
        KafkaConsumer<String, String> consumer = createKafkaConsumer("call-consumer-group");
        consumer.subscribe(Collections.singletonList(topic));
        
        long processedCount = 0;
        long lastLogTime = System.currentTimeMillis();
        
        while (true) {
            try {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(100));
                for (ConsumerRecord<String, String> record : records) {
                    String value = record.value();
                    
                    // 解析通话记录
                    CallRecord callRecord = CallRecord.parseFromCsv(value);
                    if (callRecord != null) {
                        saveCallRecord(hBaseUtil, callRecord);
                        processedCount++;
                    }
                }
                
                // 每10秒输出一次统计信息
                long currentTime = System.currentTimeMillis();
                if (currentTime - lastLogTime > 10000) {
                    System.out.println("[通话记录消费者] 已处理: " + processedCount + " 条");
                    lastLogTime = currentTime;
                }
            } catch (Exception e) {
                System.err.println("[通话记录消费者] 错误: " + e.getMessage());
            }
        }
    }
    
    /**
     * 消费短信记录
     */
    private static void consumeSmsRecords(HBaseUtil hBaseUtil) {
        String topic = PropertiesUtil.getProperty("kafka.topic.sms", "telecom-sms");
        System.out.println("[短信记录消费者] 启动，订阅主题: " + topic);
        
        KafkaConsumer<String, String> consumer = createKafkaConsumer("sms-consumer-group");
        consumer.subscribe(Collections.singletonList(topic));
        
        long processedCount = 0;
        long lastLogTime = System.currentTimeMillis();
        
        while (true) {
            try {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(100));
                for (ConsumerRecord<String, String> record : records) {
                    String value = record.value();
                    
                    // 解析短信记录
                    SmsRecord smsRecord = SmsRecord.parseFromCsv(value);
                    if (smsRecord != null) {
                        saveSmsRecord(hBaseUtil, smsRecord);
                        processedCount++;
                    }
                }
                
                // 每10秒输出一次统计信息
                long currentTime = System.currentTimeMillis();
                if (currentTime - lastLogTime > 10000) {
                    System.out.println("[短信记录消费者] 已处理: " + processedCount + " 条");
                    lastLogTime = currentTime;
                }
            } catch (Exception e) {
                System.err.println("[短信记录消费者] 错误: " + e.getMessage());
            }
        }
    }
    
    /**
     * 消费用户行为数据
     */
    private static void consumeUserBehavior(HBaseUtil hBaseUtil) {
        String topic = PropertiesUtil.getProperty("kafka.topic.user", "telecom-user");
        System.out.println("[用户行为消费者] 启动，订阅主题: " + topic);
        
        KafkaConsumer<String, String> consumer = createKafkaConsumer("user-consumer-group");
        consumer.subscribe(Collections.singletonList(topic));
        
        long processedCount = 0;
        long lastLogTime = System.currentTimeMillis();
        
        while (true) {
            try {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(100));
                for (ConsumerRecord<String, String> record : records) {
                    String value = record.value();
                    
                    // 解析用户行为
                    UserBehavior userBehavior = UserBehavior.parseFromCsv(value);
                    if (userBehavior != null) {
                        saveUserBehavior(hBaseUtil, userBehavior);
                        processedCount++;
                    }
                }
                
                // 每10秒输出一次统计信息
                long currentTime = System.currentTimeMillis();
                if (currentTime - lastLogTime > 10000) {
                    System.out.println("[用户行为消费者] 已处理: " + processedCount + " 条");
                    lastLogTime = currentTime;
                }
            } catch (Exception e) {
                System.err.println("[用户行为消费者] 错误: " + e.getMessage());
            }
        }
    }
    
    /**
     * 保存通话记录到HBase（批量模式，无需每条打印）
     */
    private static void saveCallRecord(HBaseUtil hBaseUtil, CallRecord record) {
        try {
            // RowKey: 记录ID (已经包含时间信息)
            String rowKey = record.getRecordId();
            
            String[] columns = {"record_id", "caller", "callee", "call_type", "start_time", 
                               "duration", "status", "location", "end_time"};
            String[] values = {record.getRecordId(), record.getCaller(), record.getCallee(), 
                              record.getCallType(), record.getStartTime(), record.getDuration(),
                              record.getStatus(), record.getLocation(), record.getEndTime()};
            
            hBaseUtil.insertData(NAMESPACE, "call_records", rowKey, COLUMN_FAMILY, columns, values);
            
        } catch (Exception e) {
            System.err.println("[通话记录] 保存失败: " + record.getRecordId() + " - " + e.getMessage());
        }
    }
    
    /**
     * 保存短信记录到HBase（批量模式，无需每条打印）
     */
    private static void saveSmsRecord(HBaseUtil hBaseUtil, SmsRecord record) {
        try {
            // RowKey: 记录ID
            String rowKey = record.getRecordId();
            
            String[] columns = {"record_id", "sender", "receiver", "sms_type", "send_time",
                               "content", "status", "location", "create_time"};
            String[] values = {record.getRecordId(), record.getSender(), record.getReceiver(),
                              record.getSmsType(), record.getSendTime(), record.getContent(),
                              record.getStatus(), record.getLocation(), record.getCreateTime()};
            
            hBaseUtil.insertData(NAMESPACE, "sms_records", rowKey, COLUMN_FAMILY, columns, values);
            
        } catch (Exception e) {
            System.err.println("[短信记录] 保存失败: " + record.getRecordId() + " - " + e.getMessage());
        }
    }
    
    /**
     * 保存用户行为到HBase（批量模式，无需每条打印）
     * 对应ProductLog生成的19个字段的telecom_user_behavior_raw.csv
     */
    private static void saveUserBehavior(HBaseUtil hBaseUtil, UserBehavior record) {
        try {
            // RowKey: 手机号_消费月份_数据生成时间戳（保证唯一性）
            String timestamp = record.getDataGenerateTime().replaceAll("[^0-9]", "");
            String rowKey = record.getPhoneNumber() + "_" + record.getConsumptionMonth() + "_" + timestamp;
            
            // 定义所有列名（19个字段）
            String[] columns = {
                "phone_number",         // 手机号
                "package_id",           // 套餐ID
                "package_name",         // 套餐名称
                "package_price",        // 套餐价格
                "payment_time",         // 缴费时间
                "payment_amount",       // 缴费金额
                "payment_method",       // 支付方式
                "service_ids",          // 增值业务ID（多个用;分隔）
                "service_names",        // 增值业务名称（多个用;分隔）
                "open_times",           // 开通时间（多个用;分隔）
                "cancel_times",         // 退订时间（多个用;分隔）
                "consumption_month",    // 消费月份
                "monthly_consumption",  // 月度总消费金额
                "is_overdue",           // 是否欠费（0或1）
                "overdue_amount",       // 欠费金额
                "is_suspended",         // 是否停机（0或1）
                "suspension_time",      // 停机时间
                "resumption_time",      // 复机时间
                "data_generate_time"    // 数据生成时间
            };
            
            // 对应所有字段的值
            String[] values = {
                record.getPhoneNumber(),
                record.getPackageId(),
                record.getPackageName(),
                record.getPackagePrice(),
                record.getPaymentTime(),
                record.getPaymentAmount(),
                record.getPaymentMethod(),
                record.getServiceIds(),
                record.getServiceNames(),
                record.getOpenTimes(),
                record.getCancelTimes(),
                record.getConsumptionMonth(),
                record.getMonthlyConsumption(),
                record.getIsOverdue(),
                record.getOverdueAmount(),
                record.getIsSuspended(),
                record.getSuspensionTime(),
                record.getResumptionTime(),
                record.getDataGenerateTime()
            };
            
            // 保存到HBase
            hBaseUtil.insertData(NAMESPACE, "user_behavior", rowKey, COLUMN_FAMILY, columns, values);
            
        } catch (Exception e) {
            System.err.println("[用户行为] 保存失败: " + record.getPhoneNumber() + " - " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 创建Kafka消费者
     */
    private static KafkaConsumer<String, String> createKafkaConsumer(String groupId) {
        Properties props = new Properties();
        props.put("bootstrap.servers", PropertiesUtil.getProperty("kafka.bootstrap.servers"));
        props.put("group.id", groupId);
        props.put("enable.auto.commit", "true");
        props.put("auto.commit.interval.ms", "1000");
        props.put("auto.offset.reset", "earliest");
        props.put("key.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
        props.put("value.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
        
        return new KafkaConsumer<>(props);
    }
}



