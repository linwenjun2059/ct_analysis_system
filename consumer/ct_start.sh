#!/bin/bash

echo "=========================================="
echo "  电信数据处理系统 - 虚拟机配置脚本"
echo "=========================================="
echo ""

# ============================================
# 第一步：创建Kafka主题
# ============================================
echo "【步骤1】创建Kafka主题..."
cd /home/hadoop/kafka

# 创建通话记录主题
echo "创建主题: telecom-call"
kafka-topics.sh --create \
  --bootstrap-server 192.168.9.10:9092,192.168.9.11:9092,192.168.9.12:9092 \
  --topic telecom-call \
  --partitions 3 \
  --replication-factor 2 \
  --if-not-exists

# 创建短信记录主题
echo "创建主题: telecom-sms"
kafka-topics.sh --create \
  --bootstrap-server 192.168.9.10:9092,192.168.9.11:9092,192.168.9.12:9092 \
  --topic telecom-sms \
  --partitions 3 \
  --replication-factor 2 \
  --if-not-exists

# 创建用户行为主题
echo "创建主题: telecom-user"
kafka-topics.sh --create \
  --bootstrap-server 192.168.9.10:9092,192.168.9.11:9092,192.168.9.12:9092 \
  --topic telecom-user \
  --partitions 3 \
  --replication-factor 2 \
  --if-not-exists

echo ""
echo "查看所有主题:"
kafka-topics.sh --list --bootstrap-server 192.168.9.10:9092
echo ""

# ============================================
# 第二步：创建必要的目录
# ============================================
echo "【步骤2】创建必要的目录..."
mkdir -p /home/hadoop/test/data/call-logs
mkdir -p /home/hadoop/flume/logs
mkdir -p /home/hadoop/flume/conf/custom
echo "目录创建完成"
echo ""

# ============================================
# 第三步：创建Flume配置文件
# ============================================
echo "【步骤3】创建Flume配置文件..."

# 通话记录Flume配置
cat > /home/hadoop/flume/conf/custom/flume-call.conf << 'EOF'
# 通话记录采集配置
agent.sources = tailSource
agent.channels = memoryChannel
agent.sinks = kafkaSink

# Source - 监控通话记录文件
agent.sources.tailSource.type = exec
agent.sources.tailSource.command = tail -F /home/hadoop/test/data/call-logs/call_records.csv
agent.sources.tailSource.channels = memoryChannel
agent.sources.tailSource.restart = true
agent.sources.tailSource.restartThrottle = 1000

# Channel
agent.channels.memoryChannel.type = memory
agent.channels.memoryChannel.capacity = 10000
agent.channels.memoryChannel.transactionCapacity = 1000

# Sink - Kafka (通话记录主题)
agent.sinks.kafkaSink.type = org.apache.flume.sink.kafka.KafkaSink
agent.sinks.kafkaSink.kafka.bootstrap.servers = 192.168.9.10:9092,192.168.9.11:9092,192.168.9.12:9092
agent.sinks.kafkaSink.kafka.topic = telecom-call
agent.sinks.kafkaSink.kafka.producer.acks = 1
agent.sinks.kafkaSink.kafka.flumeBatchSize = 100
agent.sinks.kafkaSink.channel = memoryChannel
EOF

# 短信记录Flume配置
cat > /home/hadoop/flume/conf/custom/flume-sms.conf << 'EOF'
# 短信记录采集配置
agent.sources = tailSource
agent.channels = memoryChannel
agent.sinks = kafkaSink

# Source - 监控短信记录文件
agent.sources.tailSource.type = exec
agent.sources.tailSource.command = tail -F /home/hadoop/test/data/call-logs/sms_records.csv
agent.sources.tailSource.channels = memoryChannel
agent.sources.tailSource.restart = true
agent.sources.tailSource.restartThrottle = 1000

# Channel
agent.channels.memoryChannel.type = memory
agent.channels.memoryChannel.capacity = 10000
agent.channels.memoryChannel.transactionCapacity = 1000

# Sink - Kafka (短信记录主题)
agent.sinks.kafkaSink.type = org.apache.flume.sink.kafka.KafkaSink
agent.sinks.kafkaSink.kafka.bootstrap.servers = 192.168.9.10:9092,192.168.9.11:9092,192.168.9.12:9092
agent.sinks.kafkaSink.kafka.topic = telecom-sms
agent.sinks.kafkaSink.kafka.producer.acks = 1
agent.sinks.kafkaSink.kafka.flumeBatchSize = 100
agent.sinks.kafkaSink.channel = memoryChannel
EOF

# 用户行为Flume配置
cat > /home/hadoop/flume/conf/custom/flume-user.conf << 'EOF'
# 用户行为采集配置
agent.sources = tailSource
agent.channels = memoryChannel
agent.sinks = kafkaSink

# Source - 监控用户行为文件
agent.sources.tailSource.type = exec
agent.sources.tailSource.command = tail -F /home/hadoop/test/data/call-logs/telecom_user_behavior_raw.csv
agent.sources.tailSource.channels = memoryChannel
agent.sources.tailSource.restart = true
agent.sources.tailSource.restartThrottle = 1000

# Channel
agent.channels.memoryChannel.type = memory
agent.channels.memoryChannel.capacity = 10000
agent.channels.memoryChannel.transactionCapacity = 1000

# Sink - Kafka (用户行为主题)
agent.sinks.kafkaSink.type = org.apache.flume.sink.kafka.KafkaSink
agent.sinks.kafkaSink.kafka.bootstrap.servers = 192.168.9.10:9092,192.168.9.11:9092,192.168.9.12:9092
agent.sinks.kafkaSink.kafka.topic = telecom-user
agent.sinks.kafkaSink.kafka.producer.acks = 1
agent.sinks.kafkaSink.kafka.flumeBatchSize = 100
agent.sinks.kafkaSink.channel = memoryChannel
EOF

echo "Flume配置文件创建完成"
echo ""

# ============================================
# 第四步：创建启动脚本
# ============================================
echo "【步骤4】创建启动脚本..."

# 创建Flume启动脚本
cat > /home/hadoop/test/telecom-project/start-flume.sh << 'EOF'
#!/bin/bash

cd /home/hadoop/flume

echo "启动Flume采集通话记录..."
nohup flume-ng agent \
  --name agent \
  --conf conf \
  --conf-file conf/custom/flume-call.conf \
  > logs/flume-call.log 2>&1 &
echo "Flume-Call PID: $!"

sleep 2

echo "启动Flume采集短信记录..."
nohup flume-ng agent \
  --name agent \
  --conf conf \
  --conf-file conf/custom/flume-sms.conf \
  > logs/flume-sms.log 2>&1 &
echo "Flume-SMS PID: $!"

sleep 2

echo "启动Flume采集用户行为..."
nohup flume-ng agent \
  --name agent \
  --conf conf \
  --conf-file conf/custom/flume-user.conf \
  > logs/flume-user.log 2>&1 &
echo "Flume-User PID: $!"

echo ""
echo "所有Flume Agent已启动"
echo "查看进程: jps | grep Application"
EOF

chmod +x /home/hadoop/test/telecom-project/start-flume.sh


# 创建数据生产者启动脚本
cat > /home/hadoop/test/telecom-project/start-producer.sh << 'EOF'
#!/bin/bash

cd /home/hadoop/test/telecom-project

echo "启动数据生产者..."
nohup java -cp ct_producer-1.0-SNAPSHOT.jar \
  producer.ProductLog /home/hadoop/test/data/call-logs/ \
  > producer.log 2>&1 &

echo "生产者 PID: $!"
echo "查看日志: tail -f /home/hadoop/test/telecom-project/producer.log"
EOF

chmod +x /home/hadoop/test/telecom-project/start-producer.sh

echo "启动脚本创建完成"
echo ""

echo "=========================================="
echo "  配置完成！"
echo "=========================================="
echo ""
echo "接下来的操作步骤："
echo ""
echo "1. 启动数据生产者:"
echo "   /home/hadoop/test/telecom-project/start-producer.sh"
echo ""
echo "2. 启动Flume采集:"
echo "   /home/hadoop/test/telecom-project/start-flume.sh"
echo ""
echo "3. 验证Kafka数据:"
echo "   cd /home/hadoop/kafka"
echo "   kafka-console-consumer.sh --bootstrap-server 192.168.9.10:9092 --topic telecom-call"
echo ""



