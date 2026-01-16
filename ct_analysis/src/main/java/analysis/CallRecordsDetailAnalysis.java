package analysis;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.hbase.HBaseConfiguration;
import org.apache.hadoop.hbase.TableName;
import org.apache.hadoop.hbase.client.*;
import org.apache.hadoop.hbase.mapreduce.TableMapReduceUtil;
import org.apache.hadoop.hbase.util.Bytes;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.Mapper;
import org.apache.hadoop.mapreduce.Reducer;
import org.apache.hadoop.hbase.io.ImmutableBytesWritable;
import org.apache.hadoop.hbase.client.Result;
import utils.JDBCInstance;
import utils.JDBCUtil;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 通话记录详情分析
 * 从 HBase telecom:call_records 读取数据，写入 MySQL call_records_detail 表
 */
public class CallRecordsDetailAnalysis {
    
    /**
     * Mapper: 从 HBase 读取通话记录
     */
    public static class CallDetailMapper extends org.apache.hadoop.hbase.mapreduce.TableMapper<NullWritable, Text> {
        private Text outputValue = new Text();
        
        @Override
        protected void map(ImmutableBytesWritable key, Result value, Context context) 
                throws IOException, InterruptedException {
            try {
                // 从 HBase 读取字段
                String callId = getValue(value, "record_id");
                String caller = getValue(value, "caller");
                String callee = getValue(value, "callee");
                String callType = getValue(value, "call_type");
                String callTime = getValue(value, "start_time");
                String duration = getValue(value, "duration");
                String status = getValue(value, "status");
                String region = getValue(value, "location");
                String timestamp = getValue(value, "end_time");
                
                if (callId == null || callId.isEmpty()) return;
                
                // 计算时长显示格式
                int durationSec = 0;
                try {
                    durationSec = Integer.parseInt(duration);
                } catch (Exception e) {
                    durationSec = 0;
                }
                String durationStr = formatDuration(durationSec);
                
                // 拼接输出：call_id|caller|callee|call_type|call_time|duration|duration_str|status|region|timestamp
                StringBuilder sb = new StringBuilder();
                sb.append(callId).append("|")
                  .append(caller).append("|")
                  .append(callee).append("|")
                  .append(callType).append("|")
                  .append(callTime).append("|")
                  .append(duration).append("|")
                  .append(durationStr).append("|")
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
        
        private String formatDuration(int seconds) {
            if (seconds < 60) {
                return seconds + "秒";
            } else if (seconds < 3600) {
                int minutes = seconds / 60;
                int secs = seconds % 60;
                return minutes + "分" + secs + "秒";
            } else {
                int hours = seconds / 3600;
                int minutes = (seconds % 3600) / 60;
                int secs = seconds % 60;
                return hours + "时" + minutes + "分" + secs + "秒";
            }
        }
    }
    
    /**
     * Reducer: 批量写入 MySQL
     */
    public static class CallDetailReducer extends Reducer<NullWritable, Text, NullWritable, NullWritable> {
        private Connection conn = null;
        private PreparedStatement ps = null;
        private int count = 0;
        private static final int BATCH_SIZE = 500;
        
        @Override
        protected void setup(Context context) throws IOException, InterruptedException {
            conn = JDBCInstance.getInstance();
            String sql = "INSERT INTO call_records_detail " +
                        "(call_id, caller_number, callee_number, call_type, call_time, duration, duration_str, status, region, timestamp, create_time) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW()) " +
                        "ON DUPLICATE KEY UPDATE " +
                        "caller_number=VALUES(caller_number), callee_number=VALUES(callee_number), " +
                        "call_type=VALUES(call_type), duration=VALUES(duration), status=VALUES(status)";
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
                    String[] fields = value.toString().split("\\|");
                    if (fields.length < 10) continue;
                    
                    ps.setString(1, fields[0]);  // call_id
                    ps.setString(2, fields[1]);  // caller_number
                    ps.setString(3, fields[2]);  // callee_number
                    ps.setString(4, fields[3]);  // call_type
                    ps.setString(5, fields[4]);  // call_time
                    ps.setInt(6, Integer.parseInt(fields[5]));  // duration
                    ps.setString(7, fields[6]);  // duration_str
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
                        System.out.println("已提交 " + BATCH_SIZE + " 条通话记录详情");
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
                    System.out.println("最终提交 " + count + " 条通话记录详情");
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
        Job job = Job.getInstance(conf, "CallRecordsDetailAnalysis");
        job.setJarByClass(CallRecordsDetailAnalysis.class);
        
        // 配置 HBase 输入
        Scan scan = new Scan();
        scan.setCaching(500);
        scan.setCacheBlocks(false);
        TableMapReduceUtil.initTableMapperJob(
            "telecom:call_records",
            scan,
            CallDetailMapper.class,
            NullWritable.class,
            Text.class,
            job
        );
        
        // 配置 Reducer
        job.setReducerClass(CallDetailReducer.class);
        job.setOutputKeyClass(NullWritable.class);
        job.setOutputValueClass(NullWritable.class);
        job.setNumReduceTasks(1);
        
        // 使用默认输出格式（不会实际输出文件）
        job.setOutputFormatClass(org.apache.hadoop.mapreduce.lib.output.NullOutputFormat.class);
        
        return job.waitForCompletion(true) ? 0 : 1;
    }
}

