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
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 用户统计汇总分析
 * 按日期统计活跃用户、新用户、欠费用户、停机用户数量
 * 活跃用户：统计当天有通话记录或短信记录的用户
 * 写入 MySQL user_statistics_summary 表
 */
public class UserStatisticsSummaryAnalysis {
    
    /**
     * Mapper: 从 HBase 读取用户行为记录并按日期分组
     */
    public static class UserSummaryMapper extends org.apache.hadoop.hbase.mapreduce.TableMapper<Text, Text> {
        private Text outputKey = new Text();
        private Text outputValue = new Text();
        
        @Override
        protected void map(ImmutableBytesWritable key, Result value, Context context) 
                throws IOException, InterruptedException {
            try {
                String phoneNumber = getValue(value, "phone_number");
                String dataGenerateTime = getValue(value, "data_generate_time");
                String isOverdue = getValue(value, "is_overdue");
                String isSuspended = getValue(value, "is_suspended");
                
                if (dataGenerateTime == null || dataGenerateTime.isEmpty()) return;
                
                // 提取日期
                String statDate;
                try {
                    statDate = dataGenerateTime.substring(0, 10); // yyyy-MM-dd
                } catch (Exception e) {
                    return;
                }
                
                // 输出格式：phone|isOverdue|isSuspended
                StringBuilder sb = new StringBuilder();
                sb.append(phoneNumber).append("|")
                  .append(isOverdue).append("|")
                  .append(isSuspended);
                
                outputKey.set(statDate);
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
     * Reducer: 汇总统计并写入 MySQL
     */
    public static class UserSummaryReducer extends Reducer<Text, Text, Text, Text> {
        private Connection conn = null;
        private PreparedStatement ps = null;
        
        @Override
        protected void setup(Context context) throws IOException, InterruptedException {
            conn = JDBCInstance.getInstance();
            String sql = "INSERT INTO user_statistics_summary " +
                        "(stat_date, active_user_count, new_user_count, overdue_user_count, suspended_user_count) " +
                        "VALUES (?, ?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE " +
                        "active_user_count=VALUES(active_user_count), " +
                        "new_user_count=VALUES(new_user_count), " +
                        "overdue_user_count=VALUES(overdue_user_count), " +
                        "suspended_user_count=VALUES(suspended_user_count)";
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
                String statDate = key.toString();
                
                Set<String> overdueUsers = new HashSet<>();
                Set<String> suspendedUsers = new HashSet<>();
                
                // 统计欠费和停机用户（从用户行为数据）
                for (Text value : values) {
                    String[] valueParts = value.toString().split("\\|");
                    if (valueParts.length < 3) continue;
                    
                    String phone = valueParts[0];
                    String isOverdue = valueParts[1];
                    String isSuspended = valueParts[2];
                    
                    // 欠费用户
                    if ("1".equals(isOverdue)) {
                        overdueUsers.add(phone);
                    }
                    
                    // 停机用户
                    if ("1".equals(isSuspended)) {
                        suspendedUsers.add(phone);
                    }
                }
                
                // 统计活跃用户：从 MySQL 查询当天有通话或短信记录的用户
                int activeUserCount = getActiveUserCount(statDate);
                
                int overdueUserCount = overdueUsers.size();
                int suspendedUserCount = suspendedUsers.size();
                
                // 新用户数暂时设为0（需要历史数据对比才能计算，这里简化处理）
                int newUserCount = 0;
                
                // 写入数据库
                ps.setString(1, statDate);
                ps.setInt(2, activeUserCount);
                ps.setInt(3, newUserCount);
                ps.setInt(4, overdueUserCount);
                ps.setInt(5, suspendedUserCount);
                ps.executeUpdate();
                conn.commit();
                
                System.out.println("日期 " + statDate + " 用户统计完成：活跃用户 " + activeUserCount + 
                                 "，欠费用户 " + overdueUserCount + "，停机用户 " + suspendedUserCount);
                
            } catch (SQLException e) {
                throw new IOException("写入数据库失败", e);
            }
        }
        
        /**
         * 查询活跃用户数：统计当天有通话记录或短信记录的去重用户数
         */
        private int getActiveUserCount(String statDate) {
            Set<String> activeUsers = new HashSet<>();
            PreparedStatement psQuery = null;
            ResultSet rs = null;
            
            try {
                // 查询通话记录中的主叫和被叫
                String callSql = "SELECT DISTINCT caller_number FROM call_records_detail " +
                                "WHERE DATE(call_time) = ? " +
                                "UNION " +
                                "SELECT DISTINCT callee_number FROM call_records_detail " +
                                "WHERE DATE(call_time) = ?";
                psQuery = conn.prepareStatement(callSql);
                psQuery.setString(1, statDate);
                psQuery.setString(2, statDate);
                rs = psQuery.executeQuery();
                
                while (rs.next()) {
                    String phone = rs.getString(1);
                    if (phone != null && !phone.isEmpty()) {
                        activeUsers.add(phone);
                    }
                }
                rs.close();
                psQuery.close();
                
                // 查询短信记录中的发送方和接收方
                String smsSql = "SELECT DISTINCT sender_number FROM sms_records_detail " +
                               "WHERE DATE(send_time) = ? " +
                               "UNION " +
                               "SELECT DISTINCT receiver_number FROM sms_records_detail " +
                               "WHERE DATE(send_time) = ?";
                psQuery = conn.prepareStatement(smsSql);
                psQuery.setString(1, statDate);
                psQuery.setString(2, statDate);
                rs = psQuery.executeQuery();
                
                while (rs.next()) {
                    String phone = rs.getString(1);
                    if (phone != null && !phone.isEmpty()) {
                        activeUsers.add(phone);
                    }
                }
                
                return activeUsers.size();
                
            } catch (SQLException e) {
                System.err.println("查询活跃用户失败: " + e.getMessage());
                return 0;
            } finally {
                try {
                    if (rs != null) rs.close();
                    if (psQuery != null) psQuery.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
        
        @Override
        protected void cleanup(Context context) throws IOException, InterruptedException {
            JDBCUtil.close(conn, ps, null);
        }
    }
    
    /**
     * 运行分析任务
     */
    public static int run(Configuration conf) throws Exception {
        Job job = Job.getInstance(conf, "UserStatisticsSummaryAnalysis");
        job.setJarByClass(UserStatisticsSummaryAnalysis.class);
        
        // 配置 HBase 输入
        Scan scan = new Scan();
        scan.setCaching(500);
        scan.setCacheBlocks(false);
        TableMapReduceUtil.initTableMapperJob(
            "telecom:user_behavior",
            scan,
            UserSummaryMapper.class,
            Text.class,
            Text.class,
            job
        );
        
        // 配置 Reducer
        job.setReducerClass(UserSummaryReducer.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);
        
        // 使用默认输出格式
        job.setOutputFormatClass(org.apache.hadoop.mapreduce.lib.output.NullOutputFormat.class);
        
        return job.waitForCompletion(true) ? 0 : 1;
    }
}

