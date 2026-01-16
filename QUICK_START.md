# 快速开始 (Quick Start)

本文档帮助你在 10 分钟内跑通整个电信数据分析系统。

## 前置条件

确保以下服务已安装并运行：

- JDK 8
- Maven 3.6+
- Hadoop 3.3.6（HDFS + YARN）
- HBase 2.4.18
- Kafka 3.7.2
- MySQL 8.0
- Zookeeper（Kafka/HBase 依赖）

## 第一步：启动基础服务

```bash
# 1. 启动 Zookeeper（3台机器）
zkServer.sh start

# 2. 启动 Hadoop
start-dfs.sh
start-yarn.sh

# 3. 启动 HBase
start-hbase.sh

# 4. 启动 Kafka（3台机器）
kafka-server-start.sh -daemon $KAFKA_HOME/config/server.properties
```

## 第二步：初始化数据库

```bash
# 登录 MySQL
mysql -u root -p

# 创建数据库并导入表结构
CREATE DATABASE db_ct_data CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE db_ct_data;
SOURCE ct_web/db_ct_data.sql;
```

## 第三步：创建 Kafka 主题

```bash
cd consumer
./ct_start.sh
```

或手动创建：

```bash
kafka-topics.sh --create --topic telecom-call --bootstrap-server localhost:9092 --partitions 3 --replication-factor 1
kafka-topics.sh --create --topic telecom-sms --bootstrap-server localhost:9092 --partitions 3 --replication-factor 1
kafka-topics.sh --create --topic telecom-user --bootstrap-server localhost:9092 --partitions 3 --replication-factor 1
```

## 第四步：编译项目

```bash
# 一键编译所有模块
mvn clean package -DskipTests -f ct_producer/pom.xml
mvn clean package -DskipTests -f consumer/pom.xml
mvn clean package -DskipTests -f ct_analysis/pom.xml
mvn clean package -DskipTests -f ct_web/pom.xml
```

## 第五步：启动数据生产

```bash
# 运行数据生产者（生成模拟数据）
cd ct_producer
java -cp target/ct_producer-1.0-SNAPSHOT-jar-with-dependencies.jar producer.ProductLog
```

## 第六步：启动数据消费

新开一个终端：

```bash
# 设置 classpath
export CLASSPATH=$CLASSPATH:$HBASE_HOME/lib/*:$KAFKA_HOME/libs/*

# 运行消费者（写入 HBase）
cd consumer
java -cp target/consumer-1.0-SNAPSHOT-jar-with-dependencies.jar com.hadoop.consumer.TelecomDataConsumer
```

## 第七步：运行数据分析

等待 HBase 中有数据后（约1分钟），新开终端运行分析任务：

```bash
cd ct_analysis
java -cp target/ct_analysis-1.0-SNAPSHOT-jar-with-dependencies.jar runner.TelecomDataAnalysisMain
```

或只运行单个任务：

```bash
# 运行通话统计汇总分析
java -cp target/ct_analysis-1.0-SNAPSHOT-jar-with-dependencies.jar runner.TelecomDataAnalysisMain 4
```

## 第八步：启动 Web 应用

```bash
# 部署到 Tomcat
cp ct_web/target/ct_web.war $TOMCAT_HOME/webapps/

# 启动 Tomcat
$TOMCAT_HOME/bin/startup.sh
```

访问：http://localhost:8080/ct_web/

## 验证系统运行

### 检查 HBase 数据

```bash
hbase shell

# 查看表
list

# 查看通话记录数量
count 'telecom:call_records'

# 扫描几条数据
scan 'telecom:call_records', {LIMIT => 5}
```

### 检查 MySQL 数据

```sql
USE db_ct_data;

-- 查看分析结果
SELECT * FROM call_statistics_summary LIMIT 10;
SELECT * FROM call_records_detail LIMIT 10;
```

### 检查 Kafka 消息

```bash
# 查看主题消息
kafka-console-consumer.sh --topic telecom-call --bootstrap-server localhost:9092 --from-beginning --max-messages 5
```

## 常见问题

### Q1: HBase 连接失败

检查 `ct_analysis/src/main/resources/hbase-site.xml` 中的 Zookeeper 地址是否正确：

```xml
<property>
    <name>hbase.zookeeper.quorum</name>
    <value>master,slave1,slave2</value>
</property>
```

### Q2: MySQL 连接失败

修改 `ct_analysis/src/main/java/utils/JDBCUtil.java` 中的数据库配置：

```java
private static final String MYSQL_URL = "jdbc:mysql://你的MySQL地址:3306/db_ct_data";
private static final String MYSQL_USERNAME = "你的用户名";
private static final String MYSQL_PASSWORD = "你的密码";
```

### Q3: Kafka 消费不到数据

1. 确认 Kafka 服务已启动
2. 确认主题已创建：`kafka-topics.sh --list --bootstrap-server localhost:9092`
3. 检查 `consumer/src/main/resources/consumer.properties` 中的 broker 地址

### Q4: MapReduce 任务失败

1. 确认 YARN 服务正常：访问 http://master:8088
2. 确认 HBase 中有数据
3. 查看日志定位具体错误

## 停止服务

```bash
# 停止 Tomcat
$TOMCAT_HOME/bin/shutdown.sh

# 停止 Kafka
kafka-server-stop.sh

# 停止 HBase
stop-hbase.sh

# 停止 Hadoop
stop-yarn.sh
stop-dfs.sh

# 停止 Zookeeper
zkServer.sh stop
```

