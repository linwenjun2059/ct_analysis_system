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
 * 通话时段分布分析
 * 按日期和小时统计通话数据，写入 MySQL call_hourly_distribution 表
 */
public class CallHourlyDistributionAnalysis {
    
    /**
     * Mapper: 从 HBase 读取通话记录并按日期+小时分组
     */
    public static class HourlyDistributionMapper extends org.apache.hadoop.hbase.mapreduce.TableMapper<Text, Text> {
        private Text outputKey = new Text();
        private Text outputValue = new Text();
        
        @Override
        protected void map(ImmutableBytesWritable key, Result value, Context context) 
                throws IOException, InterruptedException {
            try {
                String callTime = getValue(value, "start_time");
                
                if (callTime == null || callTime.isEmpty()) return;
                
                // 提取日期和小时
                // callTime格式：yyyy-MM-dd HH:mm:ss
                String statDate;
                int hourOfDay;
                try {
                    statDate = callTime.substring(0, 10); // yyyy-MM-dd
                    String hourStr = callTime.substring(11, 13); // HH
                    hourOfDay = Integer.parseInt(hourStr);
                } catch (Exception e) {
                    return;
                }
                
                // Key: date|hour
                String keyStr = statDate + "|" + hourOfDay;
                outputKey.set(keyStr);
                outputValue.set("1"); // 计数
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
    public static class HourlyDistributionReducer extends Reducer<Text, Text, Text, Text> {
        private Connection conn = null;
        private PreparedStatement ps = null;
        
        @Override
        protected void setup(Context context) throws IOException, InterruptedException {
            conn = JDBCInstance.getInstance();
            String sql = "INSERT INTO call_hourly_distribution " +
                        "(stat_date, hour_of_day, call_count) " +
                        "VALUES (?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE " +
                        "call_count=VALUES(call_count)";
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
                String[] parts = key.toString().split("\\|");
                if (parts.length < 2) return;
                
                String statDate = parts[0];
                int hourOfDay = Integer.parseInt(parts[1]);
                
                int callCount = 0;
                for (Text value : values) {
                    callCount++;
                }
                
                // 写入数据库
                ps.setString(1, statDate);
                ps.setInt(2, hourOfDay);
                ps.setInt(3, callCount);
                ps.addBatch();
                
            } catch (Exception e) {
                System.err.println("Reducer 错误: " + e.getMessage());
            }
        }
        
        @Override
        protected void cleanup(Context context) throws IOException, InterruptedException {
            try {
                if (ps != null) {
                    ps.executeBatch();
                    conn.commit();
                    System.out.println("通话时段分布统计完成");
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
        Job job = Job.getInstance(conf, "CallHourlyDistributionAnalysis");
        job.setJarByClass(CallHourlyDistributionAnalysis.class);
        
        // 配置 HBase 输入
        Scan scan = new Scan();
        scan.setCaching(500);
        scan.setCacheBlocks(false);
        TableMapReduceUtil.initTableMapperJob(
            "telecom:call_records",
            scan,
            HourlyDistributionMapper.class,
            Text.class,
            Text.class,
            job
        );
        
        // 配置 Reducer
        job.setReducerClass(HourlyDistributionReducer.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);
        
        // 使用默认输出格式
        job.setOutputFormatClass(org.apache.hadoop.mapreduce.lib.output.NullOutputFormat.class);
        
        return job.waitForCompletion(true) ? 0 : 1;
    }
}

