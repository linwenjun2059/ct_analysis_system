package analysis;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.hbase.client.Result;
import org.apache.hadoop.hbase.client.Scan;
import org.apache.hadoop.hbase.io.ImmutableBytesWritable;
import org.apache.hadoop.hbase.mapreduce.TableMapReduceUtil;
import org.apache.hadoop.hbase.util.Bytes;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.Reducer;
import utils.JDBCInstance;
import utils.JDBCUtil;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * 用户行为统计分析
 * 从 HBase telecom:user_behavior 读取数据，写入 MySQL user_behavior_statistics 表
 */
public class UserBehaviorStatisticsAnalysis {
    
    /**
     * Mapper: 从 HBase 读取用户行为记录并按手机号+月份分组
     */
    public static class UserBehaviorMapper extends org.apache.hadoop.hbase.mapreduce.TableMapper<Text, Text> {
        private Text outputKey = new Text();
        private Text outputValue = new Text();
        
        @Override
        protected void map(ImmutableBytesWritable key, Result value, Context context) 
                throws IOException, InterruptedException {
            try {
                String phoneNumber = getValue(value, "phone_number");
                String consumptionMonth = getValue(value, "consumption_month");
                String packageId = getValue(value, "package_id");
                String packageName = getValue(value, "package_name");
                String packagePrice = getValue(value, "package_price");
                String monthlyConsumption = getValue(value, "monthly_consumption");
                String serviceIds = getValue(value, "service_ids");
                String isOverdue = getValue(value, "is_overdue");
                String overdueAmount = getValue(value, "overdue_amount");
                String isSuspended = getValue(value, "is_suspended");
                
                if (phoneNumber == null || phoneNumber.isEmpty() || 
                    consumptionMonth == null || consumptionMonth.isEmpty()) return;
                
                // 计算增值服务数量
                int serviceCount = 0;
                if (serviceIds != null && !serviceIds.isEmpty() && !"NULL".equals(serviceIds)) {
                    serviceCount = serviceIds.split(";").length;
                }
                
                // Key: phone_month
                outputKey.set(phoneNumber + "|" + consumptionMonth);
                
                // Value: packageId|packageName|packagePrice|monthlyConsumption|serviceCount|isOverdue|overdueAmount|isSuspended
                StringBuilder sb = new StringBuilder();
                sb.append(packageId).append("|")
                  .append(packageName).append("|")
                  .append(packagePrice).append("|")
                  .append(monthlyConsumption).append("|")
                  .append(serviceCount).append("|")
                  .append(isOverdue).append("|")
                  .append(overdueAmount).append("|")
                  .append(isSuspended);
                
                outputValue.set(sb.toString());
                context.write(outputKey, outputValue);
                
            } catch (Exception e) {
                System.err.println("Mapper 错误: " + e.getMessage());
            }
        }
        
        private String getValue(Result result, String column) {
            byte[] value = result.getValue(Bytes.toBytes("info"), Bytes.toBytes(column));
            return value != null ? Bytes.toString(value) : "";
        }
    }
    
    /**
     * Reducer: 聚合用户行为数据并写入 MySQL
     */
    public static class UserBehaviorReducer extends Reducer<Text, Text, Text, Text> {
        private Connection conn = null;
        private PreparedStatement ps = null;
        private int batchCount = 0;
        private static final int BATCH_SIZE = 500;
        
        @Override
        protected void setup(Context context) throws IOException, InterruptedException {
            conn = JDBCInstance.getInstance();
            String sql = "INSERT INTO user_behavior_statistics " +
                        "(phone_num, stat_month, package_id, package_name, package_price, " +
                        "monthly_consumption, value_added_service_count, is_overdue, overdue_amount, is_suspended) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE " +
                        "package_id=VALUES(package_id), package_name=VALUES(package_name), " +
                        "package_price=VALUES(package_price), monthly_consumption=VALUES(monthly_consumption), " +
                        "value_added_service_count=VALUES(value_added_service_count), " +
                        "is_overdue=VALUES(is_overdue), overdue_amount=VALUES(overdue_amount), " +
                        "is_suspended=VALUES(is_suspended)";
            try {
                conn.setAutoCommit(false);
                ps = conn.prepareStatement(sql);
            } catch (SQLException e) {
                throw new IOException("初始化数据库连接失败", e);
            }
        }
        
        @Override
        protected void reduce(Text key, Iterable<Text> values, Context context) 
                throws IOException, InterruptedException {
            try {
                String[] keyParts = key.toString().split("\\|");
                if (keyParts.length < 2) return;
                
                String phoneNum = keyParts[0];
                String statMonth = keyParts[1];
                
                // 由于可能有多条记录，取最新的一条（或者聚合）
                // 这里简化处理，取第一条
                String packageId = "";
                String packageName = "";
                double packagePrice = 0.0;
                double monthlyConsumption = 0.0;
                int totalServiceCount = 0;
                int isOverdue = 0;
                double overdueAmount = 0.0;
                int isSuspended = 0;
                int recordCount = 0;
                
                for (Text value : values) {
                    String[] valueParts = value.toString().split("\\|");
                    if (valueParts.length < 8) continue;
                    
                    // 取最新的套餐信息（这里简化为取第一条）
                    if (recordCount == 0) {
                        packageId = valueParts[0];
                        packageName = valueParts[1];
                        try {
                            packagePrice = Double.parseDouble(valueParts[2]);
                            monthlyConsumption = Double.parseDouble(valueParts[3]);
                        } catch (Exception e) {
                            // 忽略
                        }
                    }
                    
                    // 累加增值服务数量
                    try {
                        totalServiceCount += Integer.parseInt(valueParts[4]);
                    } catch (Exception e) {
                        // 忽略
                    }
                    
                    // 欠费状态（任意一条欠费即为欠费）
                    if ("1".equals(valueParts[5])) {
                        isOverdue = 1;
                        try {
                            overdueAmount += Double.parseDouble(valueParts[6]);
                        } catch (Exception e) {
                            // 忽略
                        }
                    }
                    
                    // 停机状态
                    if ("1".equals(valueParts[7])) {
                        isSuspended = 1;
                    }
                    
                    recordCount++;
                }
                
                if (recordCount == 0) return;
                
                // 写入数据库
                ps.setString(1, phoneNum);
                ps.setString(2, statMonth);
                ps.setString(3, packageId);
                ps.setString(4, packageName);
                ps.setDouble(5, packagePrice);
                ps.setDouble(6, monthlyConsumption);
                ps.setInt(7, totalServiceCount);
                ps.setInt(8, isOverdue);
                ps.setDouble(9, overdueAmount);
                ps.setInt(10, isSuspended);
                ps.addBatch();
                batchCount++;
                
                if (batchCount >= BATCH_SIZE) {
                    ps.executeBatch();
                    conn.commit();
                    batchCount = 0;
                    ps.clearBatch();
                }
                
            } catch (Exception e) {
                System.err.println("Reducer 错误: " + e.getMessage());
            }
        }
        
        @Override
        protected void cleanup(Context context) throws IOException, InterruptedException {
            try {
                if (ps != null && batchCount > 0) {
                    ps.executeBatch();
                    conn.commit();
                    System.out.println("用户行为统计分析完成");
                }
            } catch (SQLException e) {
                throw new IOException("最终提交失败", e);
            } finally {
                JDBCUtil.close(conn, ps, null);
            }
        }
    }
    
    /**
     * 运行分析任务
     */
    public static int run(Configuration conf) throws Exception {
        Job job = Job.getInstance(conf, "UserBehaviorStatisticsAnalysis");
        job.setJarByClass(UserBehaviorStatisticsAnalysis.class);
        
        // 配置 HBase 输入
        Scan scan = new Scan();
        scan.setCaching(500);
        scan.setCacheBlocks(false);
        TableMapReduceUtil.initTableMapperJob(
            "telecom:user_behavior",
            scan,
            UserBehaviorMapper.class,
            Text.class,
            Text.class,
            job
        );
        
        // 配置 Reducer
        job.setReducerClass(UserBehaviorReducer.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);
        
        // 使用默认输出格式
        job.setOutputFormatClass(org.apache.hadoop.mapreduce.lib.output.NullOutputFormat.class);
        
        return job.waitForCompletion(true) ? 0 : 1;
    }
}

