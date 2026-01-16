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
 * 短信记录详情分析
 * 从 HBase telecom:sms_records 读取数据，写入 MySQL sms_records_detail 表
 */
public class SmsRecordsDetailAnalysis {
    
    /**
     * Mapper: 从 HBase 读取短信记录
     */
    public static class SmsDetailMapper extends org.apache.hadoop.hbase.mapreduce.TableMapper<NullWritable, Text> {
        private Text outputValue = new Text();
        
        @Override
        protected void map(ImmutableBytesWritable key, Result value, Context context) 
                throws IOException, InterruptedException {
            try {
                // 从 HBase 读取字段
                String smsId = getValue(value, "record_id");
                String sender = getValue(value, "sender");
                String receiver = getValue(value, "receiver");
                String smsType = getValue(value, "sms_type");
                String sendTime = getValue(value, "send_time");
                String content = getValue(value, "content");
                String status = getValue(value, "status");
                String region = getValue(value, "location");
                String timestamp = getValue(value, "create_time");
                
                if (smsId == null || smsId.isEmpty()) return;
                
                // 生成内容预览（最多100字符）
                String contentPreview = content;
                if (content != null && content.length() > 100) {
                    contentPreview = content.substring(0, 97) + "...";
                }
                
                // 拼接输出：sms_id|sender|receiver|sms_type|send_time|content|content_preview|status|region|timestamp
                StringBuilder sb = new StringBuilder();
                sb.append(smsId).append("|")
                  .append(sender).append("|")
                  .append(receiver).append("|")
                  .append(smsType).append("|")
                  .append(sendTime).append("|")
                  .append(content.replace("|", "")).append("|")  // 移除内容中的分隔符
                  .append(contentPreview.replace("|", "")).append("|")
                  .append(status).append("|")
                  .append(region).append("|")
                  .append(timestamp);
                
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
    public static class SmsDetailReducer extends Reducer<NullWritable, Text, NullWritable, NullWritable> {
        private Connection conn = null;
        private PreparedStatement ps = null;
        private int count = 0;
        private static final int BATCH_SIZE = 500;
        
        @Override
        protected void setup(Context context) throws IOException, InterruptedException {
            conn = JDBCInstance.getInstance();
            String sql = "INSERT INTO sms_records_detail " +
                        "(sms_id, sender_number, receiver_number, sms_type, send_time, content, content_preview, status, region, timestamp, create_time) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW()) " +
                        "ON DUPLICATE KEY UPDATE " +
                        "sender_number=VALUES(sender_number), receiver_number=VALUES(receiver_number), " +
                        "sms_type=VALUES(sms_type), status=VALUES(status)";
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
                    String[] fields = value.toString().split("\\|", 10);
                    if (fields.length < 10) continue;
                    
                    ps.setString(1, fields[0]);  // sms_id
                    ps.setString(2, fields[1]);  // sender_number
                    ps.setString(3, fields[2]);  // receiver_number
                    ps.setString(4, fields[3]);  // sms_type
                    ps.setString(5, fields[4]);  // send_time
                    ps.setString(6, fields[5]);  // content
                    ps.setString(7, fields[6]);  // content_preview
                    ps.setString(8, fields[7]);  // status
                    ps.setString(9, fields[8]);  // region
                    ps.setString(10, fields[9]); // timestamp
                    
                    ps.addBatch();
                    count++;
                    
                    if (count >= BATCH_SIZE) {
                        ps.executeBatch();
                        conn.commit();
                        count = 0;
                        ps.clearBatch();
                        System.out.println("已提交 " + BATCH_SIZE + " 条短信记录详情");
                    }
                }
            } catch (SQLException e) {
                throw new IOException("写入数据库失败", e);
            }
        }
        
        @Override
        protected void cleanup(Context context) throws IOException, InterruptedException {
            try {
                if (ps != null && count > 0) {
                    ps.executeBatch();
                    conn.commit();
                    System.out.println("最终提交 " + count + " 条短信记录详情");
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
        Job job = Job.getInstance(conf, "SmsRecordsDetailAnalysis");
        job.setJarByClass(SmsRecordsDetailAnalysis.class);
        
        // 配置 HBase 输入
        Scan scan = new Scan();
        scan.setCaching(500);
        scan.setCacheBlocks(false);
        TableMapReduceUtil.initTableMapperJob(
            "telecom:sms_records",
            scan,
            SmsDetailMapper.class,
            NullWritable.class,
            Text.class,
            job
        );
        
        // 配置 Reducer
        job.setReducerClass(SmsDetailReducer.class);
        job.setOutputKeyClass(NullWritable.class);
        job.setOutputValueClass(NullWritable.class);
        job.setNumReduceTasks(1);
        
        // 使用默认输出格式
        job.setOutputFormatClass(org.apache.hadoop.mapreduce.lib.output.NullOutputFormat.class);
        
        return job.waitForCompletion(true) ? 0 : 1;
    }
}

