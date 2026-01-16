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
 * 短信统计汇总分析
 * 按日期统计短信数据，写入 MySQL sms_statistics_summary 表
 */
public class SmsStatisticsSummaryAnalysis {
    
    /**
     * Mapper: 从 HBase 读取短信记录并按日期分组
     */
    public static class SmsSummaryMapper extends org.apache.hadoop.hbase.mapreduce.TableMapper<Text, Text> {
        private Text outputKey = new Text();
        private Text outputValue = new Text();
        
        @Override
        protected void map(ImmutableBytesWritable key, Result value, Context context) 
                throws IOException, InterruptedException {
            try {
                String sendTime = getValue(value, "send_time");
                String smsType = getValue(value, "sms_type");
                String status = getValue(value, "status");
                
                if (sendTime == null || sendTime.isEmpty()) return;
                
                // 提取日期
                String statDate;
                try {
                    statDate = sendTime.substring(0, 10); // yyyy-MM-dd
                } catch (Exception e) {
                    return;
                }
                
                // 输出格式：smsType|status
                StringBuilder sb = new StringBuilder();
                sb.append(smsType).append("|")
                  .append(status);
                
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
    public static class SmsSummaryReducer extends Reducer<Text, Text, Text, Text> {
        private Connection conn = null;
        private PreparedStatement ps = null;
        
        @Override
        protected void setup(Context context) throws IOException, InterruptedException {
            conn = JDBCInstance.getInstance();
            String sql = "INSERT INTO sms_statistics_summary " +
                        "(stat_date, total_sms, text_sms, multimedia_sms, system_sms, " +
                        "sent_sms, received_sms, unread_sms) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE " +
                        "total_sms=VALUES(total_sms), text_sms=VALUES(text_sms), " +
                        "multimedia_sms=VALUES(multimedia_sms), system_sms=VALUES(system_sms), " +
                        "sent_sms=VALUES(sent_sms), received_sms=VALUES(received_sms), " +
                        "unread_sms=VALUES(unread_sms)";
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
                
                int totalSms = 0;
                int textSms = 0;
                int multimediaSms = 0;
                int systemSms = 0;
                int sentSms = 0;
                int receivedSms = 0;
                int unreadSms = 0;
                
                // 统计各项数据
                for (Text value : values) {
                    String[] fields = value.toString().split("\\|");
                    if (fields.length < 2) continue;
                    
                    String smsType = fields[0];
                    String status = fields[1];
                    
                    totalSms++;
                    
                    // 统计类型
                    if ("text".equals(smsType)) {
                        textSms++;
                    } else if ("multimedia".equals(smsType)) {
                        multimediaSms++;
                    } else if ("system".equals(smsType)) {
                        systemSms++;
                    }
                    
                    // 统计状态
                    if ("sent".equals(status)) {
                        sentSms++;
                    } else if ("received".equals(status)) {
                        receivedSms++;
                    } else if ("unread".equals(status)) {
                        unreadSms++;
                    }
                }
                
                // 写入数据库
                ps.setString(1, statDate);
                ps.setInt(2, totalSms);
                ps.setInt(3, textSms);
                ps.setInt(4, multimediaSms);
                ps.setInt(5, systemSms);
                ps.setInt(6, sentSms);
                ps.setInt(7, receivedSms);
                ps.setInt(8, unreadSms);
                ps.executeUpdate();
                conn.commit();
                
                System.out.println("日期 " + statDate + " 统计完成：总短信 " + totalSms);
                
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
        Job job = Job.getInstance(conf, "SmsStatisticsSummaryAnalysis");
        job.setJarByClass(SmsStatisticsSummaryAnalysis.class);
        
        // 配置 HBase 输入
        Scan scan = new Scan();
        scan.setCaching(500);
        scan.setCacheBlocks(false);
        TableMapReduceUtil.initTableMapperJob(
            "telecom:sms_records",
            scan,
            SmsSummaryMapper.class,
            Text.class,
            Text.class,
            job
        );
        
        // 配置 Reducer
        job.setReducerClass(SmsSummaryReducer.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);
        
        // 使用默认输出格式
        job.setOutputFormatClass(org.apache.hadoop.mapreduce.lib.output.NullOutputFormat.class);
        
        return job.waitForCompletion(true) ? 0 : 1;
    }
}

