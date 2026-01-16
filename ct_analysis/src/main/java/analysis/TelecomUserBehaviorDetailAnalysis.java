package analysis;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.hbase.client.Result;
import org.apache.hadoop.hbase.client.Scan;
import org.apache.hadoop.hbase.io.ImmutableBytesWritable;
import org.apache.hadoop.hbase.mapreduce.TableMapReduceUtil;
import org.apache.hadoop.hbase.util.Bytes;
import org.apache.hadoop.io.NullWritable;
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
 * 电信用户行为原始数据分析
 * 从 HBase telecom:user_behavior 读取数据，写入 MySQL telecom_user_behavior 表
 */
public class TelecomUserBehaviorDetailAnalysis {
    
    /**
     * Mapper: 从 HBase 读取用户行为记录
     */
    public static class UserBehaviorDetailMapper extends org.apache.hadoop.hbase.mapreduce.TableMapper<NullWritable, Text> {
        private Text outputValue = new Text();
        
        @Override
        protected void map(ImmutableBytesWritable key, Result value, Context context) 
                throws IOException, InterruptedException {
            try {
                // 从 HBase 读取所有字段
                String phoneNumber = getValue(value, "phone_number");
                String packageId = getValue(value, "package_id");
                String packageName = getValue(value, "package_name");
                String packagePrice = getValue(value, "package_price");
                String paymentTime = getValue(value, "payment_time");
                String paymentAmount = getValue(value, "payment_amount");
                String paymentMethod = getValue(value, "payment_method");
                String serviceIds = getValue(value, "service_ids");
                String serviceNames = getValue(value, "service_names");
                String openTimes = getValue(value, "open_times");
                String cancelTimes = getValue(value, "cancel_times");
                String consumptionMonth = getValue(value, "consumption_month");
                String monthlyConsumption = getValue(value, "monthly_consumption");
                String isOverdue = getValue(value, "is_overdue");
                String overdueAmount = getValue(value, "overdue_amount");
                String isSuspended = getValue(value, "is_suspended");
                String suspensionTime = getValue(value, "suspension_time");
                String resumptionTime = getValue(value, "resumption_time");
                String dataGenerateTime = getValue(value, "data_generate_time");
                
                if (phoneNumber == null || phoneNumber.isEmpty() || 
                    consumptionMonth == null || consumptionMonth.isEmpty()) {
                    return;
                }
                
                // 拼接输出，使用 | 分隔符
                // 顺序：phone_num|package_id|package_name|package_price|payment_time|payment_amount|
                //      payment_method|service_ids|service_names|open_times|cancel_times|
                //      consumption_month|monthly_consumption|is_overdue|overdue_amount|
                //      is_suspended|suspension_time|resumption_time|data_generate_time
                StringBuilder sb = new StringBuilder();
                sb.append(phoneNumber).append("|")
                  .append(packageId).append("|")
                  .append(packageName).append("|")
                  .append(packagePrice).append("|")
                  .append(paymentTime).append("|")
                  .append(paymentAmount).append("|")
                  .append(paymentMethod).append("|")
                  .append(serviceIds).append("|")
                  .append(serviceNames).append("|")
                  .append(openTimes).append("|")
                  .append(cancelTimes).append("|")
                  .append(consumptionMonth).append("|")
                  .append(monthlyConsumption).append("|")
                  .append(isOverdue).append("|")
                  .append(overdueAmount).append("|")
                  .append(isSuspended).append("|")
                  .append(suspensionTime).append("|")
                  .append(resumptionTime).append("|")
                  .append(dataGenerateTime);
                
                outputValue.set(sb.toString());
                context.write(NullWritable.get(), outputValue);
                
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
     * Reducer: 批量写入 MySQL
     */
    public static class UserBehaviorDetailReducer extends Reducer<NullWritable, Text, NullWritable, NullWritable> {
        private Connection conn = null;
        private PreparedStatement ps = null;
        private int count = 0;
        private static final int BATCH_SIZE = 500;
        
        @Override
        protected void setup(Context context) throws IOException, InterruptedException {
            conn = JDBCInstance.getInstance();
            String sql = "INSERT INTO telecom_user_behavior " +
                        "(phone_num, package_id, package_name, package_price, " +
                        "payment_time, payment_amount, payment_method, " +
                        "value_added_service_id, value_added_service_name, " +
                        "service_open_time, service_cancel_time, " +
                        "consumption_month, monthly_consumption, " +
                        "is_overdue, overdue_amount, is_suspended, " +
                        "suspension_time, resumption_time, data_generate_time) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE " +
                        "package_id=VALUES(package_id), package_name=VALUES(package_name), " +
                        "package_price=VALUES(package_price), payment_time=VALUES(payment_time), " +
                        "payment_amount=VALUES(payment_amount), payment_method=VALUES(payment_method), " +
                        "value_added_service_id=VALUES(value_added_service_id), " +
                        "value_added_service_name=VALUES(value_added_service_name), " +
                        "service_open_time=VALUES(service_open_time), " +
                        "service_cancel_time=VALUES(service_cancel_time), " +
                        "monthly_consumption=VALUES(monthly_consumption), " +
                        "is_overdue=VALUES(is_overdue), overdue_amount=VALUES(overdue_amount), " +
                        "is_suspended=VALUES(is_suspended), suspension_time=VALUES(suspension_time), " +
                        "resumption_time=VALUES(resumption_time), data_generate_time=VALUES(data_generate_time)";
            try {
                conn.setAutoCommit(false);
                ps = conn.prepareStatement(sql);
            } catch (SQLException e) {
                throw new IOException("初始化数据库连接失败", e);
            }
        }
        
        @Override
        protected void reduce(NullWritable key, Iterable<Text> values, Context context) 
                throws IOException, InterruptedException {
            try {
                for (Text value : values) {
                    String[] fields = value.toString().split("\\|", 19);
                    if (fields.length < 19) continue;
                    
                    // 设置参数
                    ps.setString(1, fields[0]);   // phone_num
                    ps.setString(2, fields[1]);   // package_id
                    ps.setString(3, fields[2]);   // package_name
                    
                    // package_price
                    try {
                        ps.setDouble(4, Double.parseDouble(fields[3]));
                    } catch (Exception e) {
                        ps.setDouble(4, 0.0);
                    }
                    
                    // payment_time
                    if (fields[4] != null && !fields[4].isEmpty() && !"NULL".equals(fields[4])) {
                        ps.setString(5, fields[4]);
                    } else {
                        ps.setNull(5, java.sql.Types.TIMESTAMP);
                    }
                    
                    // payment_amount
                    try {
                        ps.setDouble(6, Double.parseDouble(fields[5]));
                    } catch (Exception e) {
                        ps.setNull(6, java.sql.Types.DECIMAL);
                    }
                    
                    // payment_method
                    ps.setString(7, fields[6]);
                    
                    // value_added_service_id
                    ps.setString(8, fields[7]);
                    
                    // value_added_service_name
                    ps.setString(9, fields[8]);
                    
                    // service_open_time
                    ps.setString(10, fields[9]);
                    
                    // service_cancel_time
                    ps.setString(11, fields[10]);
                    
                    // consumption_month
                    ps.setString(12, fields[11]);
                    
                    // monthly_consumption
                    try {
                        ps.setDouble(13, Double.parseDouble(fields[12]));
                    } catch (Exception e) {
                        ps.setDouble(13, 0.0);
                    }
                    
                    // is_overdue
                    try {
                        ps.setInt(14, Integer.parseInt(fields[13]));
                    } catch (Exception e) {
                        ps.setInt(14, 0);
                    }
                    
                    // overdue_amount
                    try {
                        ps.setDouble(15, Double.parseDouble(fields[14]));
                    } catch (Exception e) {
                        ps.setDouble(15, 0.0);
                    }
                    
                    // is_suspended
                    try {
                        ps.setInt(16, Integer.parseInt(fields[15]));
                    } catch (Exception e) {
                        ps.setInt(16, 0);
                    }
                    
                    // suspension_time
                    if (fields[16] != null && !fields[16].isEmpty() && !"NULL".equals(fields[16])) {
                        ps.setString(17, fields[16]);
                    } else {
                        ps.setNull(17, java.sql.Types.TIMESTAMP);
                    }
                    
                    // resumption_time
                    if (fields[17] != null && !fields[17].isEmpty() && !"NULL".equals(fields[17])) {
                        ps.setString(18, fields[17]);
                    } else {
                        ps.setNull(18, java.sql.Types.TIMESTAMP);
                    }
                    
                    // data_generate_time
                    ps.setString(19, fields[18]);
                    
                    ps.addBatch();
                    count++;
                    
                    if (count >= BATCH_SIZE) {
                        ps.executeBatch();
                        conn.commit();
                        count = 0;
                        ps.clearBatch();
                        System.out.println("已提交 " + BATCH_SIZE + " 条用户行为原始记录");
                    }
                }
            } catch (SQLException e) {
                System.err.println("写入数据库失败: " + e.getMessage());
                throw new IOException("写入数据库失败", e);
            }
        }
        
        @Override
        protected void cleanup(Context context) throws IOException, InterruptedException {
            try {
                if (ps != null && count > 0) {
                    ps.executeBatch();
                    conn.commit();
                    System.out.println("最终提交 " + count + " 条用户行为原始记录");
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
        Job job = Job.getInstance(conf, "TelecomUserBehaviorDetailAnalysis");
        job.setJarByClass(TelecomUserBehaviorDetailAnalysis.class);
        
        // 配置 HBase 输入
        Scan scan = new Scan();
        scan.setCaching(500);
        scan.setCacheBlocks(false);
        TableMapReduceUtil.initTableMapperJob(
            "telecom:user_behavior",
            scan,
            UserBehaviorDetailMapper.class,
            NullWritable.class,
            Text.class,
            job
        );
        
        // 配置 Reducer
        job.setReducerClass(UserBehaviorDetailReducer.class);
        job.setOutputKeyClass(NullWritable.class);
        job.setOutputValueClass(NullWritable.class);
        job.setNumReduceTasks(1);
        
        // 使用默认输出格式
        job.setOutputFormatClass(org.apache.hadoop.mapreduce.lib.output.NullOutputFormat.class);
        
        return job.waitForCompletion(true) ? 0 : 1;
    }
}

