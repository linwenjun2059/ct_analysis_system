# 电信数据分析系统 (CT Analysis System)

## 项目简介

电信数据分析系统是一个完整的大数据处理与分析平台，用于处理和分析海量电信数据（通话记录、短信记录和用户行为数据）。系统采用分层架构设计，实现了数据从生成、采集、存储到分析、可视化的全流程处理。

## 系统架构

### 整体架构图

```
┌─────────────────────────────────────────────────────────────────────────────────────┐
│                                    电信数据分析系统                                    │
├─────────────────────────────────────────────────────────────────────────────────────┤
│                                                                                     │
│  ┌─────────────────────────────────────────────────────────────────────────────┐   │
│  │                           数据展示层 (ct_web)                                │   │
│  │  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐ │   │
│  │  │  数据总览   │  │ 通话记录查询 │  │ 短信记录查询 │  │   用户消费行为分析   │ │   │
│  │  └─────────────┘  └─────────────┘  └─────────────┘  └─────────────────────┘ │   │
│  │                    Spring MVC + MyBatis + ECharts                           │   │
│  └─────────────────────────────────────────────────────────────────────────────┘   │
│                                        ▲                                           │
│                                        │ SQL查询                                   │
│                                        │                                           │
│  ┌─────────────────────────────────────┴───────────────────────────────────────┐   │
│  │                              MySQL 8.0                                       │   │
│  │  ┌──────────────────┐  ┌──────────────────┐  ┌──────────────────────────┐   │   │
│  │  │ call_records_detail│ │ sms_records_detail │ │ telecom_user_behavior    │   │   │
│  │  │ call_statistics_   │ │ sms_statistics_    │ │ user_behavior_statistics │   │   │
│  │  │   summary          │ │   summary          │ │ user_statistics_summary  │   │   │
│  │  │ call_hourly_       │ │ sms_analysis_by_   │ └──────────────────────────┘   │   │
│  │  │   distribution     │ │   phone_time       │                                │   │
│  │  │ call_region_       │ └──────────────────┘                                  │   │
│  │  │   distribution     │                        共11张分析结果表               │   │
│  │  │ call_analysis_by_  │                                                       │   │
│  │  │   phone_time       │                                                       │   │
│  │  └──────────────────┘                                                         │   │
│  └─────────────────────────────────────────────────────────────────────────────┘   │
│                                        ▲                                           │
│                                        │ MapReduce写入                             │
│                                        │                                           │
│  ┌─────────────────────────────────────┴───────────────────────────────────────┐   │
│  │                         数据分析层 (ct_analysis)                             │   │
│  │  ┌───────────────────────────────────────────────────────────────────────┐  │   │
│  │  │                    MapReduce 分析任务 (11个)                           │  │   │
│  │  │  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐   │  │   │
│  │  │  │ 通话记录详情 │  │ 短信记录详情 │  │ 用户行为详情 │  │ 通话统计汇总 │   │  │   │
│  │  │  └─────────────┘  └─────────────┘  └─────────────┘  └─────────────┘   │  │   │
│  │  │  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐   │  │   │
│  │  │  │ 短信统计汇总 │  │ 通话时段分布 │  │ 通话地域分布 │  │ 手机号通话  │   │  │   │
│  │  │  └─────────────┘  └─────────────┘  └─────────────┘  └─────────────┘   │  │   │
│  │  │  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐                    │  │   │
│  │  │  │ 手机号短信  │  │ 用户行为统计 │  │ 用户统计汇总 │                    │  │   │
│  │  │  └─────────────┘  └─────────────┘  └─────────────┘                    │  │   │
│  │  └───────────────────────────────────────────────────────────────────────┘  │   │
│  │                         Hadoop 3.3.6 + MapReduce                            │   │
│  └─────────────────────────────────────────────────────────────────────────────┘   │
│                                        ▲                                           │
│                                        │ Scan读取                                  │
│                                        │                                           │
│  ┌─────────────────────────────────────┴───────────────────────────────────────┐   │
│  │                              HBase 2.4.18                                    │   │
│  │  ┌──────────────────────┐  ┌──────────────────────┐  ┌────────────────────┐ │   │
│  │  │ telecom:call_records │  │ telecom:sms_records  │  │telecom:user_behavior│ │   │
│  │  │    (通话记录表)       │  │    (短信记录表)       │  │   (用户行为表)      │ │   │
│  │  │                      │  │                      │  │                    │ │   │
│  │  │ RowKey: phone_time   │  │ RowKey: phone_time   │  │ RowKey: phone_time │ │   │
│  │  │ CF: info             │  │ CF: info             │  │ CF: info           │ │   │
│  │  └──────────────────────┘  └──────────────────────┘  └────────────────────┘ │   │
│  └─────────────────────────────────────────────────────────────────────────────┘   │
│                                        ▲                                           │
│                                        │ 批量写入 (BufferedMutator)                │
│                                        │                                           │
│  ┌─────────────────────────────────────┴───────────────────────────────────────┐   │
│  │                         数据消费层 (consumer)                                │   │
│  │  ┌───────────────────────────────────────────────────────────────────────┐  │   │
│  │  │                     TelecomDataConsumer                               │  │   │
│  │  │  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐        │  │   │
│  │  │  │ CallRecord消费者 │  │ SmsRecord消费者  │  │UserBehavior消费者│        │  │   │
│  │  │  └─────────────────┘  └─────────────────┘  └─────────────────┘        │  │   │
│  │  └───────────────────────────────────────────────────────────────────────┘  │   │
│  │                              Kafka Consumer API                             │   │
│  └─────────────────────────────────────────────────────────────────────────────┘   │
│                                        ▲                                           │
│                                        │ 消息订阅                                  │
│                                        │                                           │
│  ┌─────────────────────────────────────┴───────────────────────────────────────┐   │
│  │                              Kafka 3.7.2                                     │   │
│  │  ┌──────────────────┐  ┌──────────────────┐  ┌──────────────────┐           │   │
│  │  │  telecom-call    │  │   telecom-sms    │  │   telecom-user   │           │   │
│  │  │   (通话主题)      │  │    (短信主题)     │  │   (用户行为主题)  │           │   │
│  │  └──────────────────┘  └──────────────────┘  └──────────────────┘           │   │
│  └─────────────────────────────────────────────────────────────────────────────┘   │
│                                        ▲                                           │
│                                        │ 消息发送                                  │
│                                        │                                           │
│  ┌─────────────────────────────────────┴───────────────────────────────────────┐   │
│  │                         数据生成层 (ct_producer)                             │   │
│  │  ┌───────────────────────────────────────────────────────────────────────┐  │   │
│  │  │                         ProductLog                                    │  │   │
│  │  │  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐        │  │   │
│  │  │  │ 通话记录生成器   │  │  短信记录生成器  │  │ 用户行为生成器   │        │  │   │
│  │  │  │ 本地/长途/国际  │  │ 文本/多媒体/系统 │  │ 套餐/缴费/增值  │        │  │   │
│  │  │  └─────────────────┘  └─────────────────┘  └─────────────────┘        │  │   │
│  │  └───────────────────────────────────────────────────────────────────────┘  │   │
│  │                              Kafka Producer API                             │   │
│  └─────────────────────────────────────────────────────────────────────────────┘   │
│                                                                                     │
└─────────────────────────────────────────────────────────────────────────────────────┘
```

### 数据流转流程

```
┌──────────────┐    ┌──────────────┐    ┌──────────────┐    ┌──────────────┐    ┌──────────────┐
│  ct_producer │───▶│    Kafka     │───▶│   consumer   │───▶│    HBase     │───▶│  ct_analysis │
│  数据生成     │    │   消息队列   │    │   数据消费    │    │   原始存储   │    │  MapReduce   │
└──────────────┘    └──────────────┘    └──────────────┘    └──────────────┘    └──────┬───────┘
                                                                                       │
                    ┌──────────────┐    ┌──────────────┐                               │
                    │    ct_web    │◀───│    MySQL     │◀──────────────────────────────┘
                    │   数据展示    │    │   分析结果   │
                    └──────────────┘    └──────────────┘
```

### 技术栈

| 层级 | 组件 | 版本 | 用途 |
|------|------|------|------|
| 数据生成 | Java | 8 | 模拟数据生成 |
| 消息队列 | Kafka | 3.7.2 | 高吞吐量消息传输 |
| 数据消费 | Kafka Consumer | 3.7.2 | 消息订阅与消费 |
| 原始存储 | HBase | 2.4.18 | 海量数据存储（列式存储） |
| 分布式计算 | Hadoop | 3.3.6 | HDFS + YARN 资源管理 |
| 批处理框架 | MapReduce | 3.3.6 | 从HBase读取数据，聚合统计后写入MySQL |
| 结果存储 | MySQL | 8.0 | 分析结果持久化 |
| Web框架 | Spring MVC | 4.3.3 | 后端REST API |
| ORM框架 | MyBatis | 3.2.1 | 数据库访问 |
| 前端框架 | Tailwind CSS | - | 响应式UI |
| 图表库 | ECharts | - | 数据可视化 |

### 核心设计

1. **分层解耦**：各模块独立部署，通过Kafka和数据库解耦
2. **批量优化**：Consumer使用BufferedMutator批量写入HBase，性能提升100倍
3. **双重存储**：HBase存原始数据（海量），MySQL存分析结果（查询快）
4. **统一入口**：ct_analysis提供统一的分析任务调度入口

## 项目结构

```
ct_analysis_system/
│
├── ct_producer/                          # 数据生产模块 - 模拟生成电信数据
│   ├── pom.xml                           # Maven配置文件
│   └── src/main/java/
│       └── producer/
│           └── ProductLog.java           # 数据生成器（通话/短信/用户行为）
│
├── consumer/                             # 数据消费模块 - Kafka消费 + HBase存储
│   ├── pom.xml                           # Maven配置文件
│   ├── ct_start.sh                       # 启动脚本（创建Kafka主题）
│   ├── ct_stop.sh                        # 停止脚本
│   └── src/main/
│       ├── java/com/hadoop/
│       │   ├── App.java                  # 应用入口
│       │   └── consumer/
│       │       ├── TelecomDataConsumer.java    # 主消费者程序
│       │       ├── HBaseConsumer.java          # HBase消费者基类
│       │       ├── hbase/
│       │       │   ├── ConnectionInstance.java # HBase连接单例
│       │       │   ├── HBaseDAO.java           # HBase数据访问层
│       │       │   └── HBaseUtil.java          # HBase工具类
│       │       ├── model/
│       │       │   ├── CallRecord.java         # 通话记录模型
│       │       │   ├── SmsRecord.java          # 短信记录模型
│       │       │   └── UserBehavior.java       # 用户行为模型
│       │       └── utils/
│       │           └── PropertiesUtil.java     # 配置文件工具类
│       └── resources/
│           ├── consumer.properties       # 生产环境配置
│           ├── consumer-local.properties # 本地开发配置
│           └── log4j.properties          # 日志配置
│
├── ct_analysis/                          # 数据分析模块 - MapReduce分析任务
│   ├── pom.xml                           # Maven配置文件
│   └── src/main/
│       ├── java/
│       │   ├── runner/
│       │   │   └── TelecomDataAnalysisMain.java  # 分析任务入口
│       │   ├── analysis/                         # 11个分析任务
│       │   │   ├── CallRecordsDetailAnalysis.java        # 1.通话记录详情
│       │   │   ├── SmsRecordsDetailAnalysis.java         # 2.短信记录详情
│       │   │   ├── TelecomUserBehaviorDetailAnalysis.java# 3.用户行为详情
│       │   │   ├── CallStatisticsSummaryAnalysis.java    # 4.通话统计汇总
│       │   │   ├── SmsStatisticsSummaryAnalysis.java     # 5.短信统计汇总
│       │   │   ├── CallHourlyDistributionAnalysis.java   # 6.通话时段分布
│       │   │   ├── CallRegionDistributionAnalysis.java   # 7.通话地域分布
│       │   │   ├── CallAnalysisByPhoneTimeAnalysis.java  # 8.手机号通话分析
│       │   │   ├── SmsAnalysisByPhoneTimeAnalysis.java   # 9.手机号短信分析
│       │   │   ├── UserBehaviorStatisticsAnalysis.java   # 10.用户行为统计
│       │   │   └── UserStatisticsSummaryAnalysis.java    # 11.用户统计汇总
│       │   └── utils/
│       │       ├── JDBCUtil.java         # MySQL连接工具
│       │       ├── JDBCInstance.java     # JDBC连接单例
│       │       └── LRUCache.java         # LRU缓存工具
│       └── resources/
│           ├── core-site.xml             # Hadoop核心配置
│           ├── hdfs-site.xml             # HDFS配置
│           ├── hbase-site.xml            # HBase配置
│           └── log4j.properties          # 日志配置
│
├── ct_web/                               # Web展示模块 - SSM架构
│   ├── pom.xml                           # Maven配置文件
│   ├── db_ct_data.sql                    # 数据库初始化脚本
│   └── src/main/
│       ├── java/com/
│       │   ├── controller/               # 控制器层
│       │   │   ├── DashboardController.java      # 数据总览
│       │   │   ├── CallRecordController.java     # 通话记录查询
│       │   │   ├── SmsRecordController.java      # 短信记录查询
│       │   │   ├── UserAnalysisController.java   # 用户行为分析
│       │   │   ├── CallLogController.java        # 通话日志
│       │   │   └── UserController.java           # 用户管理
│       │   ├── service/                  # 服务层
│       │   │   ├── DashboardService.java
│       │   │   ├── CallRecordService.java
│       │   │   ├── SmsRecordService.java
│       │   │   ├── UserAnalysisService.java
│       │   │   ├── CallLogService.java
│       │   │   ├── UserService.java
│       │   │   └── impl/                 # 服务实现类
│       │   ├── dao/                      # 数据访问层
│       │   │   ├── DashboardDAO.java
│       │   │   ├── CallRecordDAO.java
│       │   │   ├── SmsRecordDAO.java
│       │   │   ├── UserAnalysisDAO.java
│       │   │   ├── CallLogDAO.java
│       │   │   └── UserDao.java
│       │   ├── model/                    # 数据模型
│       │   │   ├── CallRecordDetail.java         # 通话记录详情
│       │   │   ├── CallStatisticsSummary.java    # 通话统计汇总
│       │   │   ├── CallHourlyDistribution.java   # 通话时段分布
│       │   │   ├── CallRegionDistribution.java   # 通话地域分布
│       │   │   ├── CallAnalysisByPhoneTime.java  # 手机号通话分析
│       │   │   ├── SmsRecordDetail.java          # 短信记录详情
│       │   │   ├── SmsStatisticsSummary.java     # 短信统计汇总
│       │   │   ├── SmsAnalysisByPhoneTime.java   # 手机号短信分析
│       │   │   ├── UserBehaviorStatistics.java   # 用户行为统计
│       │   │   ├── UserStatisticsSummary.java    # 用户统计汇总
│       │   │   ├── CallLog.java                  # 通话日志
│       │   │   ├── User.java                     # 用户
│       │   │   ├── QueryInfo.java                # 查询条件
│       │   │   └── Result.java                   # 统一响应结果
│       │   └── exception/
│       │       └── GlobalExceptionHandler.java   # 全局异常处理
│       ├── resources/
│       │   ├── spring/                   # Spring配置
│       │   │   ├── applicationContext.xml        # 主配置
│       │   │   ├── applicationContext-spring.xml # Spring配置
│       │   │   └── applicationContext-mybatis.xml# MyBatis配置
│       │   ├── mapper/                   # MyBatis映射文件
│       │   │   ├── DashboardMapper.xml
│       │   │   ├── CallRecordMapper.xml
│       │   │   ├── SmsRecordMapper.xml
│       │   │   ├── UserAnalysisMapper.xml
│       │   │   ├── CallLog.xml
│       │   │   └── User.xml
│       │   ├── properties/
│       │   │   └── jdbc.properties       # 数据库连接配置
│       │   └── log4j.properties          # 日志配置
│       └── webapp/
│           ├── index.html                # 前端入口页面
│           ├── WEB-INF/
│           │   └── web.xml               # Web应用配置
│           ├── js/
│           │   ├── app.js                # 前端主逻辑
│           │   ├── api.js                # API调用封装
│           │   └── echarts.min.js        # ECharts图表库
│           ├── jsp/
│           │   ├── index.jsp             # JSP首页
│           │   └── CallLogListEchart.jsp # 通话日志图表页
│           ├── css/                      # 样式文件
│           └── img/                      # 图片资源
│
└── README.md                             # 项目说明文档
```

## 各模块功能说明

### 1. ct_producer（数据生产模块）

**主要功能**：
- 模拟生成通话记录数据（本地/长途/国际/视频通话）
- 模拟生成短信记录数据（文本/多媒体/系统短信）
- 模拟生成用户行为数据（套餐、缴费、增值业务等）
- 通过Kafka发送至三个主题：`telecom-call`、`telecom-sms`、`telecom-user`

**技术实现**：Java随机数据生成 + Kafka Producer API

### 2. consumer（数据消费模块）

**主要功能**：
- 从Kafka消费三类数据（通话记录、短信记录、用户行为）
- 自动创建HBase命名空间和表结构
- 将数据写入HBase的三张表：
  - `telecom:call_records`（通话记录）
  - `telecom:sms_records`（短信记录）
  - `telecom:user_behavior`（用户行为）

**技术亮点**：
- 批量写入优化：使用BufferedMutator替代Table，批量大小100条/批
- 智能刷新机制：时间触发（5秒）+ 数量触发（100条）双重保障
- 性能优化：写入速度从0.55条/秒提升至55-550条/秒（100-1000倍）
- 资源优化：ConcurrentHashMap缓存Mutator对象，避免重复创建

### 3. ct_analysis（数据分析模块）

**主要功能**：实现11个分析任务，从HBase读取数据进行MapReduce分析并存入MySQL

**分析任务列表**：

1. **通话记录详情分析** (`call_records_detail`)：从HBase读取通话记录，转换格式后存入MySQL
2. **短信记录详情分析** (`sms_records_detail`)：从HBase读取短信记录，转换格式后存入MySQL
3. **用户行为原始记录分析** (`telecom_user_behavior`)：从HBase读取用户行为原始数据，转换格式后存入MySQL
4. **通话统计汇总分析** (`call_statistics_summary`)：按日期统计通话数据
5. **短信统计汇总分析** (`sms_statistics_summary`)：按日期统计短信数据
6. **通话时段分布分析** (`call_hourly_distribution`)：按日期和小时统计通话分布
7. **通话地域分布分析** (`call_region_distribution`)：按日期和地域统计通话分布
8. **按手机号和时间的通话分析** (`call_analysis_by_phone_time`)：多维度统计每个手机号的通话情况
9. **按手机号和时间的短信分析** (`sms_analysis_by_phone_time`)：多维度统计每个手机号的短信情况
10. **用户行为统计分析** (`user_behavior_statistics`)：按手机号和月份统计用户行为
11. **用户统计汇总分析** (`user_statistics_summary`)：按日期统计用户状态

### 4. ct_web（Web展示模块）

**主要功能**：
- **数据总览**：当日通话总量、平均时长、活跃用户数、短信总量
- **通话记录查询**：支持多条件查询（手机号、通话类型、时间范围、状态）
- **短信记录查询**：支持多条件查询（手机号、短信类型、时间范围、状态）
- **用户消费行为分析**：套餐偏好、缴费习惯、增值业务、消费波动、欠费历史

**技术实现**：
- 后端：Spring MVC + MyBatis + MySQL
- 前端：Tailwind CSS + Chart.js（折线图、柱状图、饼图、雷达图）
- 数据可视化：实时加载，支持CDN备用加载机制
- 响应式设计：支持PC端和移动端

## 环境要求

### 硬件要求
- **服务器**：至少3台服务器组成的集群（推荐配置：8核CPU、16G内存、500G硬盘）
- **开发环境**：4核CPU、8G内存以上的开发机

### 软件要求
- **操作系统**：Linux（推荐CentOS 7或Ubuntu 18.04）
- **JDK**：Java 8
- **Hadoop**：3.3.6
- **HBase**：2.4.18
- **Kafka**：3.7.2
- **Flume**：1.9.0（用于数据采集）
- **MySQL**：8.0
- **Redis**：5.0+（可选，用于缓存）
- **Tomcat**：8.5+（用于部署Web应用）
- **Maven**：3.6.0+（用于项目构建）

## 部署说明

### 1. 环境准备

1. **安装基础软件**：JDK、Maven、MySQL、Redis等
2. **部署Hadoop集群**：配置HDFS、YARN等服务
3. **部署HBase集群**：配置HBase服务
4. **部署Kafka集群**：配置Kafka broker
5. **部署Flume**：用于数据采集

### 2. 项目部署

#### 2.1 数据库准备

```sql
-- 创建数据库
CREATE DATABASE db_ct_data CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

-- 导入表结构
-- 请参考 ct_web/db_ct_data.sql 文件
```

#### 2.2 配置Kafka主题

使用ct_start.sh脚本创建必要的Kafka主题：

```bash
./ct_start.sh
```

#### 2.3 编译打包

```bash
# 编译ct_producer
cd ct_producer
mvn clean package

# 编译consumer
cd ../consumer
mvn clean package

# 编译ct_analysis
cd ../ct_analysis
mvn clean package

# 编译ct_web
cd ../ct_web
mvn clean package
```

#### 2.4 部署Web应用

将ct_web打包生成的war文件部署到Tomcat：

```bash
cp ct_web/target/ct_web.war $TOMCAT_HOME/webapps/
```

## 使用说明


### 1. 启动环境

```bash
zkServer.sh start(三台)
start-dfs.sh
start-yarn.sh
start-hbase.sh
kafka-server-start.sh /home/hadoop/apps/kafka/config/server.properties(三台)
```


### 2. 启动数据生产、采集和消费

```bash
# 启动Flume 采集数据，启动数据生产
./start_flume.sh
./start_products.sh

# 运行消费者程序
export CLASSPATH=.:$CLASSPATH:$JAVA_HOME/lib:$JRE_HOME/lib
export CLASSPATH=$CLASSPATH:/home/hadoop/apps/hbase/lib/*
export CLASSPATH=$CLASSPATH:/home/hadoop/apps/kafka/libs/*
java -cp consumer-1.0-SNAPSHOT-jar-with-dependencies.jar consumer.KafkaConsumerApp
或者在IDEA中运行`KafkaConsumerApp`主类。

```

### 3. 运行数据分析任务

在IDEA中运行`TelecomDataAnalysisMain`主类：

```
runner.TelecomDataAnalysisMain
```

或者运行单个分析任务：

```
runner.TelecomDataAnalysisMain <任务编号或任务名称>
```

任务编号和名称对照：
- `1` 或 `call_records_detail` - 通话记录详情分析
- `2` 或 `sms_records_detail` - 短信记录详情分析
- `3` 或 `user_behavior_detail` - 用户行为原始记录分析
- `4` 或 `call_statistics_summary` - 通话统计汇总分析
- `5` 或 `sms_statistics_summary` - 短信统计汇总分析
- `6` 或 `call_hourly_distribution` - 通话时段分布分析
- `7` 或 `call_region_distribution` - 通话地域分布分析
- `8` 或 `call_analysis_by_phone_time` - 按手机号和时间的通话分析
- `9` 或 `sms_analysis_by_phone_time` - 按手机号和时间的短信分析
- `10` 或 `user_behavior_statistics` - 用户行为统计分析
- `11` 或 `user_statistics_summary` - 用户统计汇总分析

### 4. 访问Web界面

启动Tomcat后，通过浏览器访问：

```
http://localhost:8080/ct_web/
```

## 配置文件说明

### 1. 数据库配置

修改`ct_analysis/src/main/java/utils/JDBCUtil.java`中的数据库连接信息：

```java
private static final String MYSQL_DRIVER_CLASS = "com.mysql.cj.jdbc.Driver";
private static final String MYSQL_URL = "jdbc:mysql://master:3306/db_ct_data?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai";
private static final String MYSQL_USERNAME = "root";
private static final String MYSQL_PASSWORD = "Lwj@2026";
```

### 2. HBase配置

确保`ct_analysis/src/main/resources`目录下有正确的HBase配置文件：
- `core-site.xml`
- `hbase-site.xml`
- `hdfs-site.xml`


## 停止服务

使用ct_stop.sh脚本停止所有服务：


