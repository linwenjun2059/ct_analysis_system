package runner;

import analysis.*;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.hbase.HBaseConfiguration;

/**
 * 电信数据分析系统主程序
 * 协调执行所有分析任务
 */
public class TelecomDataAnalysisMain {
    
    public static void main(String[] args) {
        try {
            System.out.println("========================================");
            System.out.println("电信数据分析系统启动");
            System.out.println("========================================\n");
            
            // 创建 HBase 配置
            Configuration conf = HBaseConfiguration.create();
            
            // 如果指定了任务参数，只执行指定任务
            if (args.length > 0) {
                String taskName = args[0];
                runSpecificTask(conf, taskName);
            } else {
                // 否则执行所有任务
                runAllTasks(conf);
            }
            
            System.out.println("\n========================================");
            System.out.println("电信数据分析系统完成");
            System.out.println("========================================");
            
        } catch (Exception e) {
            System.err.println("分析任务执行失败: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
    
    /**
     * 执行所有分析任务
     */
    private static void runAllTasks(Configuration conf) throws Exception {
        int taskNum = 1;
        
        // 1. 通话记录详情分析
        System.out.println("\n[" + taskNum++ + "/11] 开始执行：通话记录详情分析");
        System.out.println("----------------------------------------");
        int status = CallRecordsDetailAnalysis.run(conf);
        if (status != 0) {
            System.err.println("通话记录详情分析失败！");
            return;
        }
        System.out.println("✓ 通话记录详情分析完成\n");
        
        // 2. 短信记录详情分析
        System.out.println("[" + taskNum++ + "/11] 开始执行：短信记录详情分析");
        System.out.println("----------------------------------------");
        status = SmsRecordsDetailAnalysis.run(conf);
        if (status != 0) {
            System.err.println("短信记录详情分析失败！");
            return;
        }
        System.out.println("✓ 短信记录详情分析完成\n");
        
        // 3. 用户行为原始记录分析
        System.out.println("[" + taskNum++ + "/11] 开始执行：用户行为原始记录分析");
        System.out.println("----------------------------------------");
        status = TelecomUserBehaviorDetailAnalysis.run(conf);
        if (status != 0) {
            System.err.println("用户行为原始记录分析失败！");
            return;
        }
        System.out.println("✓ 用户行为原始记录分析完成\n");
        
        // 4. 通话统计汇总分析
        System.out.println("[" + taskNum++ + "/11] 开始执行：通话统计汇总分析");
        System.out.println("----------------------------------------");
        status = CallStatisticsSummaryAnalysis.run(conf);
        if (status != 0) {
            System.err.println("通话统计汇总分析失败！");
            return;
        }
        System.out.println("✓ 通话统计汇总分析完成\n");
        
        // 5. 短信统计汇总分析
        System.out.println("[" + taskNum++ + "/11] 开始执行：短信统计汇总分析");
        System.out.println("----------------------------------------");
        status = SmsStatisticsSummaryAnalysis.run(conf);
        if (status != 0) {
            System.err.println("短信统计汇总分析失败！");
            return;
        }
        System.out.println("✓ 短信统计汇总分析完成\n");
        
        // 6. 通话时段分布分析
        System.out.println("[" + taskNum++ + "/11] 开始执行：通话时段分布分析");
        System.out.println("----------------------------------------");
        status = CallHourlyDistributionAnalysis.run(conf);
        if (status != 0) {
            System.err.println("通话时段分布分析失败！");
            return;
        }
        System.out.println("✓ 通话时段分布分析完成\n");
        
        // 7. 通话地域分布分析
        System.out.println("[" + taskNum++ + "/11] 开始执行：通话地域分布分析");
        System.out.println("----------------------------------------");
        status = CallRegionDistributionAnalysis.run(conf);
        if (status != 0) {
            System.err.println("通话地域分布分析失败！");
            return;
        }
        System.out.println("✓ 通话地域分布分析完成\n");
        
        // 8. 按手机号和时间的通话分析
        System.out.println("[" + taskNum++ + "/11] 开始执行：按手机号和时间的通话分析");
        System.out.println("----------------------------------------");
        status = CallAnalysisByPhoneTimeAnalysis.run(conf);
        if (status != 0) {
            System.err.println("按手机号和时间的通话分析失败！");
            return;
        }
        System.out.println("✓ 按手机号和时间的通话分析完成\n");
        
        // 9. 按手机号和时间的短信分析
        System.out.println("[" + taskNum++ + "/11] 开始执行：按手机号和时间的短信分析");
        System.out.println("----------------------------------------");
        status = SmsAnalysisByPhoneTimeAnalysis.run(conf);
        if (status != 0) {
            System.err.println("按手机号和时间的短信分析失败！");
            return;
        }
        System.out.println("✓ 按手机号和时间的短信分析完成\n");
        
        // 10. 用户行为统计分析
        System.out.println("[" + taskNum++ + "/11] 开始执行：用户行为统计分析");
        System.out.println("----------------------------------------");
        status = UserBehaviorStatisticsAnalysis.run(conf);
        if (status != 0) {
            System.err.println("用户行为统计分析失败！");
            return;
        }
        System.out.println("✓ 用户行为统计分析完成\n");
        
        // 11. 用户统计汇总分析
        System.out.println("[" + taskNum++ + "/11] 开始执行：用户统计汇总分析");
        System.out.println("----------------------------------------");
        status = UserStatisticsSummaryAnalysis.run(conf);
        if (status != 0) {
            System.err.println("用户统计汇总分析失败！");
            return;
        }
        System.out.println("✓ 用户统计汇总分析完成\n");
    }
    
    /**
     * 执行指定的分析任务
     */
    private static void runSpecificTask(Configuration conf, String taskName) throws Exception {
        System.out.println("执行指定任务: " + taskName);
        System.out.println("----------------------------------------\n");
        
        int status = -1;
        
        switch (taskName.toLowerCase()) {
            case "call_records_detail":
            case "1":
                status = CallRecordsDetailAnalysis.run(conf);
                break;
                
            case "sms_records_detail":
            case "2":
                status = SmsRecordsDetailAnalysis.run(conf);
                break;
                
            case "telecom_user_behavior_detail":
            case "user_behavior_detail":
            case "3":
                status = TelecomUserBehaviorDetailAnalysis.run(conf);
                break;
                
            case "call_statistics_summary":
            case "4":
                status = CallStatisticsSummaryAnalysis.run(conf);
                break;
                
            case "sms_statistics_summary":
            case "5":
                status = SmsStatisticsSummaryAnalysis.run(conf);
                break;
                
            case "call_hourly_distribution":
            case "6":
                status = CallHourlyDistributionAnalysis.run(conf);
                break;
                
            case "call_region_distribution":
            case "7":
                status = CallRegionDistributionAnalysis.run(conf);
                break;
                
            case "call_analysis_by_phone_time":
            case "8":
                status = CallAnalysisByPhoneTimeAnalysis.run(conf);
                break;
                
            case "sms_analysis_by_phone_time":
            case "9":
                status = SmsAnalysisByPhoneTimeAnalysis.run(conf);
                break;
                
            case "user_behavior_statistics":
            case "10":
                status = UserBehaviorStatisticsAnalysis.run(conf);
                break;
                
            case "user_statistics_summary":
            case "11":
                status = UserStatisticsSummaryAnalysis.run(conf);
                break;
                
            default:
                System.err.println("未知任务: " + taskName);
                System.err.println("\n可用任务:");
                System.err.println("  1 或 call_records_detail - 通话记录详情分析");
                System.err.println("  2 或 sms_records_detail - 短信记录详情分析");
                System.err.println("  3 或 user_behavior_detail - 用户行为原始记录分析");
                System.err.println("  4 或 call_statistics_summary - 通话统计汇总分析");
                System.err.println("  5 或 sms_statistics_summary - 短信统计汇总分析");
                System.err.println("  6 或 call_hourly_distribution - 通话时段分布分析");
                System.err.println("  7 或 call_region_distribution - 通话地域分布分析");
                System.err.println("  8 或 call_analysis_by_phone_time - 按手机号和时间的通话分析");
                System.err.println("  9 或 sms_analysis_by_phone_time - 按手机号和时间的短信分析");
                System.err.println("  10 或 user_behavior_statistics - 用户行为统计分析");
                System.err.println("  11 或 user_statistics_summary - 用户统计汇总分析");
                System.exit(1);
        }
        
        if (status != 0) {
            System.err.println("任务执行失败！");
            System.exit(1);
        }
        
        System.out.println("\n✓ 任务执行成功");
    }
}

