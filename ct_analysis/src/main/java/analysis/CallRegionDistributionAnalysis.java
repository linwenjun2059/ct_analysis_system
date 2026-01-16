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
import java.util.Map;

/**
 * 通话地域分布分析
 * 按日期和地域统计通话数据，写入 MySQL call_region_distribution 表
 */
public class CallRegionDistributionAnalysis {
    
    /**
     * Mapper: 从 HBase 读取通话记录并按日期+地域分组
     */
    public static class RegionDistributionMapper extends org.apache.hadoop.hbase.mapreduce.TableMapper<Text, Text> {
        private Text outputKey = new Text();
        private Text outputValue = new Text();
        
        @Override
        protected void map(ImmutableBytesWritable key, Result value, Context context) 
                throws IOException, InterruptedException {
            try {
                String callTime = getValue(value, "start_time");
                String region = getValue(value, "location");
                
                if (callTime == null || callTime.isEmpty() || region == null || region.isEmpty()) return;
                
                // 提取日期
                String statDate;
                try {
                    statDate = callTime.substring(0, 10); // yyyy-MM-dd
                } catch (Exception e) {
                    return;
                }
                
                // Key: date|region
                String keyStr = statDate + "|" + region;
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
    public static class RegionDistributionReducer extends Reducer<Text, Text, Text, Text> {
        private Connection conn = null;
        private PreparedStatement ps = null;
        private Map<String, Integer> dateTotal = new HashMap<>();
        private Map<String, Map<String, Integer>> dateCounts = new HashMap<>();
        
        @Override
        protected void setup(Context context) throws IOException, InterruptedException {
            conn = JDBCInstance.getInstance();
            try {
                conn.setAutoCommit(false);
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
                String region = parts[1];
                
                int callCount = 0;
                for (Text value : values) {
                    callCount++;
                }
                
                // 存储到内存中，稍后计算比例
                if (!dateCounts.containsKey(statDate)) {
                    dateCounts.put(statDate, new HashMap<String, Integer>());
                    dateTotal.put(statDate, 0);
                }
                
                dateCounts.get(statDate).put(region, callCount);
                dateTotal.put(statDate, dateTotal.get(statDate) + callCount);
                
            } catch (Exception e) {
                System.err.println("Reducer 错误: " + e.getMessage());
            }
        }
        
        @Override
        protected void cleanup(Context context) throws IOException, InterruptedException {
            try {
                String sql = "INSERT INTO call_region_distribution " +
                            "(stat_date, region, call_count, proportion) " +
                            "VALUES (?, ?, ?, ?) " +
                            "ON DUPLICATE KEY UPDATE " +
                            "call_count=VALUES(call_count), proportion=VALUES(proportion)";
                ps = conn.prepareStatement(sql);
                
                // 计算比例并写入
                for (String statDate : dateCounts.keySet()) {
                    int total = dateTotal.get(statDate);
                    Map<String, Integer> regionCounts = dateCounts.get(statDate);
                    
                    for (Map.Entry<String, Integer> entry : regionCounts.entrySet()) {
                        String region = entry.getKey();
                        int callCount = entry.getValue();
                        double proportion = total > 0 ? (double) callCount * 100 / total : 0.0;
                        proportion = Math.round(proportion * 100) / 100.0;
                        
                        ps.setString(1, statDate);
                        ps.setString(2, region);
                        ps.setInt(3, callCount);
                        ps.setDouble(4, proportion);
                        ps.addBatch();
                    }
                }
                
                ps.executeBatch();
                conn.commit();
                System.out.println("通话地域分布统计完成");
                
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
        Job job = Job.getInstance(conf, "CallRegionDistributionAnalysis");
        job.setJarByClass(CallRegionDistributionAnalysis.class);
        
        // 配置 HBase 输入
        Scan scan = new Scan();
        scan.setCaching(500);
        scan.setCacheBlocks(false);
        TableMapReduceUtil.initTableMapperJob(
            "telecom:call_records",
            scan,
            RegionDistributionMapper.class,
            Text.class,
            Text.class,
            job
        );
        
        // 配置 Reducer
        job.setReducerClass(RegionDistributionReducer.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);
        job.setNumReduceTasks(1);  // 使用1个reducer以便统一计算比例
        
        // 使用默认输出格式
        job.setOutputFormatClass(org.apache.hadoop.mapreduce.lib.output.NullOutputFormat.class);
        
        return job.waitForCompletion(true) ? 0 : 1;
    }
}

