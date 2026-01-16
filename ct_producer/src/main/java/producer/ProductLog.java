package producer;

import java.io.*;
import java.text.*;
import java.util.*;

public class ProductLog {
    // 时间范围调整为2024年
    private String startTime = "2024-01-01";
    private String endTime = "2024-12-31";
    // 统一的时间格式化工具（Java 7兼容）
    private SimpleDateFormat sdfFull = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    private SimpleDateFormat sdfMonth = new SimpleDateFormat("yyyy-MM");

    // 基础数据集合：替换为34个省级行政区
    private List<String> phoneList = new ArrayList<String>();
    private List<String> regions = Arrays.asList(
            "北京市", "天津市", "河北省", "山西省", "内蒙古自治区",
            "辽宁省", "吉林省", "黑龙江省", "上海市", "江苏省",
            "浙江省", "安徽省", "福建省", "江西省", "山东省",
            "河南省", "湖北省", "湖南省", "广东省", "广西壮族自治区",
            "海南省", "重庆市", "四川省", "贵州省", "云南省",
            "西藏自治区", "陕西省", "甘肃省", "青海省", "宁夏回族自治区",
            "新疆维吾尔自治区", "香港特别行政区", "澳门特别行政区", "台湾省"
    );

    // 枚举数据（保留callTypes中的international）
    private String[] callTypes = {"local", "long", "international", "video"};
    private String[] callStatuses = {"connected", "unconnected"};
    private String[] smsTypes = {"text", "multimedia", "system"};
    private String[] smsStatuses = {"sent", "received", "unread"};
    private String[] paymentMethods = {"微信", "支付宝", "银行卡", "线下营业厅"};
    private String[] packageIds = {"P202405_01", "P202405_02", "P202405_03", "P202406_01", "P202406_02"};
    private String[] packageNames = {
            "5G 畅享 99元套餐",
            "5G 畅享 129元套餐",
            "5G 畅享 199元套餐",
            "4G 全国不限量套餐",
            "5G 智享 299元套餐"
    };
    private double[] packagePrices = {99.0, 129.0, 199.0, 89.0, 299.0};
    private String[] valueAddedServiceIds = {"V001", "V002", "V003", "V004", "V005"};
    private String[] valueAddedServiceNames = {
            "彩铃", "云盘会员（100G）", "流量加餐包（10G）",
            "国际漫游", "来电显示"
    };

    // 初始化手机号数据
    public void initData() {
        phoneList.add("13800138000");
        phoneList.add("13900139000");
        phoneList.add("13700137000");
        phoneList.add("13600136000");
        phoneList.add("13500135000");
        phoneList.add("18600186000");
        phoneList.add("18500185000");
        phoneList.add("18400184000");
        phoneList.add("17800178000");
        phoneList.add("17700177000");
        phoneList.add("15900159000");
        phoneList.add("15800158000");
        phoneList.add("15700157000");
        phoneList.add("15600156000");
        phoneList.add("15500155000");
        phoneList.add("14700147000");
        phoneList.add("14500145000");
        phoneList.add("19900199000");
        phoneList.add("19800198000");
        phoneList.add("16600166000");
        phoneList.add("13000130000");
        phoneList.add("13100131000");
        phoneList.add("13200132000");
        phoneList.add("15000150000");
        phoneList.add("15100151000");
        phoneList.add("15200152000");
        phoneList.add("15300153000");
        phoneList.add("18000180000");
        phoneList.add("18100181000");
        phoneList.add("18900189000");
        phoneList.add("17000170000");
        phoneList.add("17100171000");
        phoneList.add("17200172000");
        phoneList.add("17300173000");
        phoneList.add("17500175000");
        phoneList.add("17600176000");
        phoneList.add("16500165000");
        phoneList.add("16700167000");
        phoneList.add("19100191000");
        phoneList.add("19300193000");
    }

    // 生成随机时间（返回格式化字符串，范围限定在2024年）
    private String randomBuildTime(String start, String end) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            Date startDate = sdf.parse(start);
            Date endDate = sdf.parse(end);

            if (endDate.getTime() <= startDate.getTime()) {
                return sdfFull.format(startDate); // 边界处理
            }

            long randomTS = startDate.getTime() + (long) ((endDate.getTime() - startDate.getTime()) * Math.random());
            return sdfFull.format(new Date(randomTS));
        } catch (ParseException e) {
            e.printStackTrace();
            return sdfFull.format(new Date()); // 异常时返回当前时间
        }
    }

    // 生成通话记录（call_records.csv）
    private String generateCallRecord() {
        String callerNumber = phoneList.get((int) (Math.random() * phoneList.size()));
        String calleeNumber;

        // 取消国际号码生成，100%使用国内号码（与主叫不同）
        do {
            calleeNumber = phoneList.get((int) (Math.random() * phoneList.size()));
        } while (calleeNumber.equals(callerNumber));

        String callType = callTypes[(int) (Math.random() * callTypes.length)]; // 保留international类型
        String callTime = randomBuildTime(startTime, endTime); // 时间限定在2024年
        String timestamp = callTime;
        String status = callStatuses[(int) (Math.random() * callStatuses.length)];
        int duration = "connected".equals(status) ? 1 + (int) (Math.random() * 3600) : 0;
        String region = regions.get((int) (Math.random() * regions.size())); // 34个省级行政区随机
        String callId = "C" + callTime.replaceAll("[^0-9]", "");

        StringBuilder callRecord = new StringBuilder();
        callRecord.append(callId).append(",")
                .append(callerNumber).append(",")
                .append(calleeNumber).append(",")
                .append(callType).append(",")
                .append(callTime).append(",")
                .append(duration).append(",")
                .append(status).append(",")
                .append(region).append(",")
                .append(timestamp);
        return callRecord.toString();
    }

    // 生成短信记录（sms_records.csv）
    private String generateSmsRecord() {
        String senderNumber = phoneList.get((int) (Math.random() * phoneList.size()));
        String receiverNumber;

        do {
            receiverNumber = phoneList.get((int) (Math.random() * phoneList.size()));
        } while (receiverNumber.equals(senderNumber));

        String smsType = smsTypes[(int) (Math.random() * smsTypes.length)];
        String sendTime = randomBuildTime(startTime, endTime); // 时间限定在2024年
        String timestamp = sendTime;
        String status = smsStatuses[(int) (Math.random() * smsStatuses.length)];
        String region = regions.get((int) (Math.random() * regions.size())); // 34个省级行政区随机
        String[] contents = {
                "今天下午三点的会议记得参加，地点在3楼会议室",
                "您的验证码是：" + (100000 + (int) (Math.random() * 900000)),
                "明天天气降温，记得添衣",
                "您的快递已放在小区驿站，请及时取件",
                "本月话费已出账，金额129元，请及时缴费",
                "系统通知：您的套餐流量已使用90%",
                "周末有空一起聚餐吗？"
        };
        String content = contents[(int) (Math.random() * contents.length)];
        String smsId = "S" + sendTime.replaceAll("[^0-9]", "");

        StringBuilder smsRecord = new StringBuilder();
        smsRecord.append(smsId).append(",")
                .append(senderNumber).append(",")
                .append(receiverNumber).append(",")
                .append(smsType).append(",")
                .append(sendTime).append(",")
                .append(content).append(",")
                .append(status).append(",")
                .append(region).append(",")
                .append(timestamp);
        return smsRecord.toString();
    }

    // 生成用户行为记录：时间范围调整为2024年
    private String generateUserBehavior() {
        String phoneNum = phoneList.get((int) (Math.random() * phoneList.size()));

        int packageIndex = (int) (Math.random() * packageIds.length);
        String packageId = packageIds[packageIndex];
        String packageName = packageNames[packageIndex];
        double packagePrice = packagePrices[packageIndex];

        // 缴费时间限定在2024年
        String paymentTime = randomBuildTime("2024-01-01", "2024-12-31");
        double paymentAmount = packagePrice + (int) (Math.random() * 100);
        String paymentMethod = paymentMethods[(int) (Math.random() * paymentMethods.length)];

        // 增值业务处理（分隔符保持;）
        List<Integer> serviceIndexes = new ArrayList<Integer>();
        int serviceCount = 1 + (int) (Math.random() * 3); // 1-3项增值业务
        for (int i = 0; i < serviceCount; i++) {
            int idx = (int) (Math.random() * valueAddedServiceIds.length);
            if (!serviceIndexes.contains(idx)) {
                serviceIndexes.add(idx);
            }
        }

        StringBuilder serviceIds = new StringBuilder();
        StringBuilder serviceNames = new StringBuilder();
        StringBuilder openTimes = new StringBuilder();
        StringBuilder cancelTimes = new StringBuilder();
        for (int i = 0; i < serviceIndexes.size(); i++) {
            int idx = serviceIndexes.get(i);
            serviceIds.append(valueAddedServiceIds[idx]);
            serviceNames.append(valueAddedServiceNames[idx]);

            // 开通时间限定在2024年
            String openTime = randomBuildTime("2024-01-01", "2024-12-31");
            openTimes.append(openTime);

            // 退订时间限定在2024年（且晚于开通时间）
            if (Math.random() > 0.7) {
                String[] openTimeParts = openTime.split(" ");
                String cancelTime = randomBuildTime(openTimeParts[0], "2024-12-31");
                cancelTimes.append(cancelTime);
            } else {
                cancelTimes.append("NULL");
            }

            if (i < serviceIndexes.size() - 1) {
                serviceIds.append(";");
                serviceNames.append(";");
                openTimes.append(";");
                cancelTimes.append(";");
            }
        }

        // 消费月份限定在2024年
        String consumptionMonth;
        try {
            Date randomDate = sdfFull.parse(randomBuildTime("2024-01-01", "2024-12-31"));
            consumptionMonth = sdfMonth.format(randomDate);
        } catch (ParseException e) {
            consumptionMonth = "2024-01"; // 异常时默认值
        }

        // 月度总消费金额
        double monthlyConsumption = packagePrice +
                (serviceCount * (5 + (int) (Math.random() * 20))) + // 增值业务费（每项5-24元）
                (int) (Math.random() * 50); // 超出套餐费用（0-49元）
        monthlyConsumption = Math.round(monthlyConsumption * 10) / 10.0; // 保留1位小数

        // 欠费状态
        int isOverdue = Math.random() > 0.9 ? 1 : 0; // 10%概率欠费
        double overdueAmount = isOverdue == 1 ?
                Math.round((50 + (int) (Math.random() * 200)) * 10) / 10.0 : 0.0;

        // 停机状态（时间限定在2024年）
        int isSuspended = (isOverdue == 1 && Math.random() > 0.5) ? 1 : 0;
        String suspensionTime = isSuspended == 1 ?
                randomBuildTime(paymentTime.split(" ")[0], "2024-12-31") : "NULL";
        String resumptionTime = isSuspended == 1 && Math.random() > 0.5 ?
                randomBuildTime(suspensionTime.split(" ")[0], "2024-12-31") : "NULL";

        // 数据生成时间限定在2024年
        String dataGenerateTime = randomBuildTime(startTime, endTime);

        // 拼接用户行为记录
        StringBuilder behaviorRecord = new StringBuilder();
        behaviorRecord.append(phoneNum).append(",")
                .append(packageId).append(",")
                .append(packageName).append(",")
                .append(packagePrice).append(",")
                .append(paymentTime).append(",")
                .append(paymentAmount).append(",")
                .append(paymentMethod).append(",")
                .append(serviceIds.toString()).append(",")
                .append(serviceNames.toString()).append(",")
                .append(openTimes.toString()).append(",")
                .append(cancelTimes.toString()).append(",")
                .append(consumptionMonth).append(",")
                .append(monthlyConsumption).append(",")
                .append(isOverdue).append(",")
                .append(overdueAmount).append(",")
                .append(isSuspended).append(",")
                .append(suspensionTime).append(",")
                .append(resumptionTime).append(",")
                .append(dataGenerateTime);
        return behaviorRecord.toString();
    }

    // 持续写入数据
    public void writeData(String basePath) {
        try {
            OutputStreamWriter callWriter = new OutputStreamWriter(
                    new FileOutputStream(new File(basePath, "call_records.csv"), true), "UTF-8");
            OutputStreamWriter smsWriter = new OutputStreamWriter(
                    new FileOutputStream(new File(basePath, "sms_records.csv"), true), "UTF-8");
            OutputStreamWriter behaviorWriter = new OutputStreamWriter(
                    new FileOutputStream(new File(basePath, "telecom_user_behavior_raw.csv"), true), "UTF-8");

            long callCount = 0, smsCount = 0, behaviorCount = 0;
            long lastLogTime = System.currentTimeMillis();
            
            System.out.println("========== 数据生成器启动 ==========");
            System.out.println("输出目录: " + basePath);
            System.out.println("每10秒统计一次，减少日志输出");
            System.out.println("=====================================\n");

            while (true) {
                double random = Math.random();
                String data = "";
                if (random < 0.4) {
                    data = generateCallRecord();
                    callWriter.write(data + "\n");
                    callWriter.flush();
                    callCount++;
                } else if (random < 0.7) {
                    data = generateSmsRecord();
                    smsWriter.write(data + "\n");
                    smsWriter.flush();
                    smsCount++;
                } else {
                    data = generateUserBehavior();
                    behaviorWriter.write(data + "\n");
                    behaviorWriter.flush();
                    behaviorCount++;
                }

                // 每10秒输出一次统计
                long currentTime = System.currentTimeMillis();
                if (currentTime - lastLogTime > 10000) {
                    System.out.println("[数据生成统计] 通话: " + callCount + " 条, 短信: " + 
                                     smsCount + " 条, 用户行为: " + behaviorCount + " 条");
                    lastLogTime = currentTime;
                }

                // 优化：减少sleep时间，提升数据生成速度
                // 原来: Thread.sleep(100 + (int) (Math.random() * 900)); // 平均550ms，约1.8条/秒
                // 优化后: 10-50ms，约25-100条/秒
                Thread.sleep(10 + (int) (Math.random() * 40));
            }

        } catch (IOException e) {
            e.printStackTrace();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        if (args == null || args.length == 0) {
            System.out.println("请指定输出目录路径");
            return;
        }

        ProductLog generator = new ProductLog();
        generator.initData();
        generator.writeData(args[0]);
    }
}