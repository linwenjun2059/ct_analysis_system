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
import java.text.SimpleDateFormat;

/**
 * 通话统计汇总分析
 * 按日期统计通话数据，写入 MySQL call_statistics_summary 表
 */
public class CallStatisticsSummaryAnalysis {
    
    /**
     * Mapper: 从 HBase 读取通话记录并按日期分组
     */
    public static class CallSummaryMapper extends org.apache.hadoop.hbase.mapreduce.TableMapper<Text, Text> {
        private Text outputKey = new Text();
        private Text outputValue = new Text();
        private SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
        
        @Override
        protected void map(ImmutableBytesWritable key, Result value, Context context) 
                throws IOException, InterruptedException {
            try {
                String callTime = getValue(value, "start_time");
                String duration = getValue(value, "duration");
                String status = getValue(value, "status");
                String callType = getValue(value, "call_type");
                
                if (callTime == null || callTime.isEmpty()) return;
                
                // 提取日期
                String statDate;
                try {
                    statDate = callTime.substring(0, 10); // yyyy-MM-dd
                } catch (Exception e) {
                    return;
                }
                
                // 输出格式：duration|status|callType
                StringBuilder sb = new StringBuilder();
                sb.append(duration).append("|")
                  .append(status).append("|")
                  .append(callType);
                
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
    public static class CallSummaryReducer extends Reducer<Text, Text, Text, Text> {
        private Connection conn = null;
        private PreparedStatement ps = null;
        
        @Override
        protected void setup(Context context) throws IOException, InterruptedException {
            conn = JDBCInstance.getInstance();
            String sql = "INSERT INTO call_statistics_summary " +
                        "(stat_date, total_calls, avg_duration, connected_calls, unconnected_calls, " +
                        "local_calls, long_calls, international_calls, video_calls) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE " +
                        "total_calls=VALUES(total_calls), avg_duration=VALUES(avg_duration), " +
                        "connected_calls=VALUES(connected_calls), unconnected_calls=VALUES(unconnected_calls), " +
                        "local_calls=VALUES(local_calls), long_calls=VALUES(long_calls), " +
                        "international_calls=VALUES(international_calls), video_calls=VALUES(video_calls)";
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
                
                int totalCalls = 0;
                long totalDuration = 0;
                int connectedCalls = 0;
                int unconnectedCalls = 0;
                int localCalls = 0;
                int longCalls = 0;
                int internationalCalls = 0;
                int videoCalls = 0;
                
                // 统计各项数据
                for (Text value : values) {
                    String[] fields = value.toString().split("\\|");
                    if (fields.length < 3) continue;
                    
                    String duration = fields[0];
                    String status = fields[1];
                    String callType = fields[2];
                    
                    totalCalls++;
                    
                    // 统计时长
                    try {
                        totalDuration += Long.parseLong(duration);
                    } catch (Exception e) {
                        // 忽略
                    }
                    
                    // 统计状态
                    if ("connected".equals(status)) {
                        connectedCalls++;
                    } else if ("unconnected".equals(status)) {
                        unconnectedCalls++;
                    }
                    
                    // 统计类型
                    if ("local".equals(callType)) {
                        localCalls++;
                    } else if ("long".equals(callType)) {
                        longCalls++;
                    } else if ("international".equals(callType)) {
                        internationalCalls++;
                    } else if ("video".equals(callType)) {
                        videoCalls++;
                    }
                }
                
                // 计算平均时长
                double avgDuration = totalCalls > 0 ? (double) totalDuration / totalCalls : 0.0;
                avgDuration = Math.round(avgDuration * 100) / 100.0;
                
                // 写入数据库
                ps.setString(1, statDate);
                ps.setInt(2, totalCalls);
                ps.setDouble(3, avgDuration);
                ps.setInt(4, connectedCalls);
                ps.setInt(5, unconnectedCalls);
                ps.setInt(6, localCalls);
                ps.setInt(7, longCalls);
                ps.setInt(8, internationalCalls);
                ps.setInt(9, videoCalls);
                ps.executeUpdate();
                conn.commit();
                
                System.out.println("日期 " + statDate + " 统计完成：总通话 " + totalCalls + 
                                 "，平均时长 " + avgDuration + " 秒");
                
            } catch (SQLException e) {
                throw new IOException("写入数据库失败", e);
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
        Job job = Job.getInstance(conf, "CallStatisticsSummaryAnalysis");
        job.setJarByClass(CallStatisticsSummaryAnalysis.class);
        
        // 配置 HBase 输入
        Scan scan = new Scan();
        scan.setCaching(500);
        scan.setCacheBlocks(false);
        TableMapReduceUtil.initTableMapperJob(
            "telecom:call_records",
            scan,
            CallSummaryMapper.class,
            Text.class,
            Text.class,
            job
        );
        
        // 配置 Reducer
        job.setReducerClass(CallSummaryReducer.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);
        
        // 使用默认输出格式
        job.setOutputFormatClass(org.apache.hadoop.mapreduce.lib.output.NullOutputFormat.class);
        
        return job.waitForCompletion(true) ? 0 : 1;
    }
}

