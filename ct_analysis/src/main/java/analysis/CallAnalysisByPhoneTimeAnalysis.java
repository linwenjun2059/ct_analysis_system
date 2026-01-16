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
import java.util.Calendar;
import java.util.Date;

/**
 * 按手机号和时间维度的通话分析
 * 统计每个手机号在不同时间维度（小时/天/周/月）的通话情况
 * 写入 MySQL call_analysis_by_phone_time 表
 */
public class CallAnalysisByPhoneTimeAnalysis {
    
    /**
     * Mapper: 从 HBase 读取通话记录并输出多个维度
     */
    public static class CallPhoneTimeMapper extends org.apache.hadoop.hbase.mapreduce.TableMapper<Text, Text> {
        private Text outputKey = new Text();
        private Text outputValue = new Text();
        
        @Override
        protected void map(ImmutableBytesWritable key, Result value, Context context) 
                throws IOException, InterruptedException {
            try {
                String caller = getValue(value, "caller");
                String callee = getValue(value, "callee");
                String callTime = getValue(value, "start_time");
                String callType = getValue(value, "call_type");
                String status = getValue(value, "status");
                String durationStr = getValue(value, "duration");
                
                if (callTime == null || callTime.isEmpty()) return;
                
                int duration = 0;
                try {
                    duration = Integer.parseInt(durationStr);
                } catch (Exception e) {
                    duration = 0;
                }
                
                // 解析时间
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                Date date = sdf.parse(callTime);
                Calendar cal = Calendar.getInstance();
                cal.setTime(date);
                
                // 提取各时间维度
                String year = String.format("%04d", cal.get(Calendar.YEAR));
                String month = String.format("%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);
                String day = String.format("%04d-%02d-%02d", cal.get(Calendar.YEAR), 
                                          cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
                String hour = String.format("%04d-%02d-%02d %02d", cal.get(Calendar.YEAR), 
                                           cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH), 
                                           cal.get(Calendar.HOUR_OF_DAY));
                
                // 计算周（年-周数）
                int weekOfYear = cal.get(Calendar.WEEK_OF_YEAR);
                String week = String.format("%04d-W%02d", cal.get(Calendar.YEAR), weekOfYear);
                
                // 判断时长区间
                String durationRange = getDurationRange(duration);
                
                // 输出格式：callType|status|duration|durationRange
                String valueStr = callType + "|" + status + "|" + duration + "|" + durationRange;
                outputValue.set(valueStr);
                
                // 主叫数据 - 多个时间维度
                emitForDimensions(context, caller, "caller", hour, day, week, month, callType);
                
                // 被叫数据 - 多个时间维度
                emitForDimensions(context, callee, "callee", hour, day, week, month, callType);
                
            } catch (Exception e) {
                System.err.println("Mapper 错误: " + e.getMessage());
            }
        }
        
        private void emitForDimensions(Context context, String phone, String role, 
                                      String hour, String day, String week, String month, String callType) 
                throws IOException, InterruptedException {
            // Key格式：phone|role|dimension|timeValue|callType
            outputKey.set(phone + "|" + role + "|hour|" + hour + "|" + callType);
            context.write(outputKey, outputValue);
            
            outputKey.set(phone + "|" + role + "|day|" + day + "|" + callType);
            context.write(outputKey, outputValue);
            
            outputKey.set(phone + "|" + role + "|week|" + week + "|" + callType);
            context.write(outputKey, outputValue);
            
            outputKey.set(phone + "|" + role + "|month|" + month + "|" + callType);
            context.write(outputKey, outputValue);
        }
        
        private String getDurationRange(int duration) {
            if (duration <= 60) return "0-1";
            else if (duration <= 180) return "1-3";
            else if (duration <= 300) return "3-5";
            else if (duration <= 600) return "5-10";
            else return "10+";
        }
        
        private String getValue(Result result, String column) {
            byte[] value = result.getValue(Bytes.toBytes("info"), Bytes.toBytes(column));
            return value != null ? Bytes.toString(value) : "";
        }
    }
    
    /**
     * Reducer: 汇总统计并写入 MySQL
     */
    public static class CallPhoneTimeReducer extends Reducer<Text, Text, Text, Text> {
        private Connection conn = null;
        private PreparedStatement ps = null;
        private int batchCount = 0;
        private static final int BATCH_SIZE = 500;
        
        @Override
        protected void setup(Context context) throws IOException, InterruptedException {
            conn = JDBCInstance.getInstance();
            String sql = "INSERT INTO call_analysis_by_phone_time " +
                        "(phone_num, caller_or_callee, time_dimension, time_value, call_type, " +
                        "total_count, connected_count, unconnected_count, " +
                        "duration_0_1, duration_1_3, duration_3_5, duration_5_10, duration_10plus, " +
                        "total_duration, avg_duration) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE " +
                        "total_count=VALUES(total_count), connected_count=VALUES(connected_count), " +
                        "unconnected_count=VALUES(unconnected_count), " +
                        "duration_0_1=VALUES(duration_0_1), duration_1_3=VALUES(duration_1_3), " +
                        "duration_3_5=VALUES(duration_3_5), duration_5_10=VALUES(duration_5_10), " +
                        "duration_10plus=VALUES(duration_10plus), " +
                        "total_duration=VALUES(total_duration), avg_duration=VALUES(avg_duration)";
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
                if (keyParts.length < 5) return;
                
                String phone = keyParts[0];
                String role = keyParts[1];
                String dimension = keyParts[2];
                String timeValue = keyParts[3];
                String callType = keyParts[4];
                
                int totalCount = 0;
                int connectedCount = 0;
                int unconnectedCount = 0;
                int duration01 = 0;
                int duration13 = 0;
                int duration35 = 0;
                int duration510 = 0;
                int duration10plus = 0;
                long totalDuration = 0;
                
                // 统计
                for (Text value : values) {
                    String[] valueParts = value.toString().split("\\|");
                    if (valueParts.length < 4) continue;
                    
                    String status = valueParts[1];
                    int duration = Integer.parseInt(valueParts[2]);
                    String durationRange = valueParts[3];
                    
                    totalCount++;
                    totalDuration += duration;
                    
                    if ("connected".equals(status)) {
                        connectedCount++;
                    } else if ("unconnected".equals(status)) {
                        unconnectedCount++;
                    }
                    
                    // 统计时长区间
                    if ("0-1".equals(durationRange)) duration01++;
                    else if ("1-3".equals(durationRange)) duration13++;
                    else if ("3-5".equals(durationRange)) duration35++;
                    else if ("5-10".equals(durationRange)) duration510++;
                    else if ("10+".equals(durationRange)) duration10plus++;
                }
                
                double avgDuration = totalCount > 0 ? (double) totalDuration / totalCount : 0.0;
                avgDuration = Math.round(avgDuration * 10) / 10.0;
                
                // 写入数据库
                ps.setString(1, phone);
                ps.setString(2, role);
                ps.setString(3, dimension);
                ps.setString(4, timeValue);
                ps.setString(5, callType);
                ps.setInt(6, totalCount);
                ps.setInt(7, connectedCount);
                ps.setInt(8, unconnectedCount);
                ps.setInt(9, duration01);
                ps.setInt(10, duration13);
                ps.setInt(11, duration35);
                ps.setInt(12, duration510);
                ps.setInt(13, duration10plus);
                ps.setInt(14, (int) totalDuration);
                ps.setDouble(15, avgDuration);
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
                    System.out.println("按手机号和时间的通话分析完成");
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
        Job job = Job.getInstance(conf, "CallAnalysisByPhoneTimeAnalysis");
        job.setJarByClass(CallAnalysisByPhoneTimeAnalysis.class);
        
        // 配置 HBase 输入
        Scan scan = new Scan();
        scan.setCaching(500);
        scan.setCacheBlocks(false);
        TableMapReduceUtil.initTableMapperJob(
            "telecom:call_records",
            scan,
            CallPhoneTimeMapper.class,
            Text.class,
            Text.class,
            job
        );
        
        // 配置 Reducer
        job.setReducerClass(CallPhoneTimeReducer.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);
        
        // 使用默认输出格式
        job.setOutputFormatClass(org.apache.hadoop.mapreduce.lib.output.NullOutputFormat.class);
        
        return job.waitForCompletion(true) ? 0 : 1;
    }
}

