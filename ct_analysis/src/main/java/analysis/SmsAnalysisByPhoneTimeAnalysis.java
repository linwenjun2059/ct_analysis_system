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
 * 按手机号和时间维度的短信分析
 * 统计每个手机号在不同时间维度（小时/天/周/月）的短信情况
 * 写入 MySQL sms_analysis_by_phone_time 表
 */
public class SmsAnalysisByPhoneTimeAnalysis {
    
    /**
     * Mapper: 从 HBase 读取短信记录并输出多个维度
     */
    public static class SmsPhoneTimeMapper extends org.apache.hadoop.hbase.mapreduce.TableMapper<Text, Text> {
        private Text outputKey = new Text();
        private Text outputValue = new Text();
        
        @Override
        protected void map(ImmutableBytesWritable key, Result value, Context context) 
                throws IOException, InterruptedException {
            try {
                String sender = getValue(value, "sender");
                String receiver = getValue(value, "receiver");
                String sendTime = getValue(value, "send_time");
                String smsType = getValue(value, "sms_type");
                String status = getValue(value, "status");
                String content = getValue(value, "content");
                
                if (sendTime == null || sendTime.isEmpty()) return;
                
                // 计算字数
                int wordCount = content != null ? content.length() : 0;
                
                // 解析时间
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                Date date = sdf.parse(sendTime);
                Calendar cal = Calendar.getInstance();
                cal.setTime(date);
                
                // 提取各时间维度
                String hour = String.format("%04d-%02d-%02d %02d", cal.get(Calendar.YEAR), 
                                           cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH), 
                                           cal.get(Calendar.HOUR_OF_DAY));
                String day = String.format("%04d-%02d-%02d", cal.get(Calendar.YEAR), 
                                          cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
                int weekOfYear = cal.get(Calendar.WEEK_OF_YEAR);
                String week = String.format("%04d-W%02d", cal.get(Calendar.YEAR), weekOfYear);
                String month = String.format("%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);
                
                // 输出格式：smsType|status|wordCount
                String valueStr = smsType + "|" + status + "|" + wordCount;
                outputValue.set(valueStr);
                
                // 发送方数据
                emitForDimensions(context, sender, "sender", hour, day, week, month, smsType);
                
                // 接收方数据
                emitForDimensions(context, receiver, "receiver", hour, day, week, month, smsType);
                
            } catch (Exception e) {
                System.err.println("Mapper 错误: " + e.getMessage());
            }
        }
        
        private void emitForDimensions(Context context, String phone, String role, 
                                      String hour, String day, String week, String month, String smsType) 
                throws IOException, InterruptedException {
            // Key格式：phone|role|dimension|timeValue|smsType
            outputKey.set(phone + "|" + role + "|hour|" + hour + "|" + smsType);
            context.write(outputKey, outputValue);
            
            outputKey.set(phone + "|" + role + "|day|" + day + "|" + smsType);
            context.write(outputKey, outputValue);
            
            outputKey.set(phone + "|" + role + "|week|" + week + "|" + smsType);
            context.write(outputKey, outputValue);
            
            outputKey.set(phone + "|" + role + "|month|" + month + "|" + smsType);
            context.write(outputKey, outputValue);
        }
        
        private String getValue(Result result, String column) {
            byte[] value = result.getValue(Bytes.toBytes("info"), Bytes.toBytes(column));
            return value != null ? Bytes.toString(value) : "";
        }
    }
    
    /**
     * Reducer: 汇总统计并写入 MySQL
     */
    public static class SmsPhoneTimeReducer extends Reducer<Text, Text, Text, Text> {
        private Connection conn = null;
        private PreparedStatement ps = null;
        private int batchCount = 0;
        private static final int BATCH_SIZE = 500;
        
        @Override
        protected void setup(Context context) throws IOException, InterruptedException {
            conn = JDBCInstance.getInstance();
            String sql = "INSERT INTO sms_analysis_by_phone_time " +
                        "(phone_num, sender_or_receiver, time_dimension, time_value, sms_type, " +
                        "total_count, sent_count, received_count, unread_count, " +
                        "total_words, avg_words) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE " +
                        "total_count=VALUES(total_count), sent_count=VALUES(sent_count), " +
                        "received_count=VALUES(received_count), unread_count=VALUES(unread_count), " +
                        "total_words=VALUES(total_words), avg_words=VALUES(avg_words)";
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
                String smsType = keyParts[4];
                
                int totalCount = 0;
                int sentCount = 0;
                int receivedCount = 0;
                int unreadCount = 0;
                long totalWords = 0;
                
                // 统计
                for (Text value : values) {
                    String[] valueParts = value.toString().split("\\|");
                    if (valueParts.length < 3) continue;
                    
                    String status = valueParts[1];
                    int wordCount = Integer.parseInt(valueParts[2]);
                    
                    totalCount++;
                    totalWords += wordCount;
                    
                    if ("sent".equals(status)) {
                        sentCount++;
                    } else if ("received".equals(status)) {
                        receivedCount++;
                    } else if ("unread".equals(status)) {
                        unreadCount++;
                    }
                }
                
                double avgWords = totalCount > 0 ? (double) totalWords / totalCount : 0.0;
                avgWords = Math.round(avgWords * 10) / 10.0;
                
                // 写入数据库
                ps.setString(1, phone);
                ps.setString(2, role);
                ps.setString(3, dimension);
                ps.setString(4, timeValue);
                ps.setString(5, smsType);
                ps.setInt(6, totalCount);
                ps.setInt(7, sentCount);
                ps.setInt(8, receivedCount);
                ps.setInt(9, unreadCount);
                ps.setInt(10, (int) totalWords);
                ps.setDouble(11, avgWords);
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
                    System.out.println("按手机号和时间的短信分析完成");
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
        Job job = Job.getInstance(conf, "SmsAnalysisByPhoneTimeAnalysis");
        job.setJarByClass(SmsAnalysisByPhoneTimeAnalysis.class);
        
        // 配置 HBase 输入
        Scan scan = new Scan();
        scan.setCaching(500);
        scan.setCacheBlocks(false);
        TableMapReduceUtil.initTableMapperJob(
            "telecom:sms_records",
            scan,
            SmsPhoneTimeMapper.class,
            Text.class,
            Text.class,
            job
        );
        
        // 配置 Reducer
        job.setReducerClass(SmsPhoneTimeReducer.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);
        
        // 使用默认输出格式
        job.setOutputFormatClass(org.apache.hadoop.mapreduce.lib.output.NullOutputFormat.class);
        
        return job.waitForCompletion(true) ? 0 : 1;
    }
}

