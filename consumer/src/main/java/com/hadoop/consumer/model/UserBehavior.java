package com.hadoop.consumer.model;

/**
 * 用户行为记录数据模型
 * 字段较多，包含套餐、消费、增值服务等信息
 * 对应ProductLog中生成的telecom_user_behavior_raw.csv，共19个字段
 */
public class UserBehavior {
    private String phoneNumber;         // 手机号
    private String packageId;           // 套餐ID
    private String packageName;         // 套餐名称
    private String packagePrice;        // 套餐价格
    private String paymentTime;         // 缴费时间
    private String paymentAmount;       // 缴费金额
    private String paymentMethod;       // 支付方式
    private String serviceIds;          // 增值业务ID（多个用;分隔）
    private String serviceNames;        // 增值业务名称（多个用;分隔）
    private String openTimes;           // 开通时间（多个用;分隔）
    private String cancelTimes;         // 退订时间（多个用;分隔）
    private String consumptionMonth;    // 消费月份
    private String monthlyConsumption;  // 月度总消费金额
    private String isOverdue;           // 是否欠费（0或1）
    private String overdueAmount;       // 欠费金额
    private String isSuspended;         // 是否停机（0或1）
    private String suspensionTime;      // 停机时间
    private String resumptionTime;      // 复机时间
    private String dataGenerateTime;    // 数据生成时间
    
    public UserBehavior() {}
    
    /**
     * 从CSV行解析用户行为记录
     * 字段顺序（共19个）：
     * phoneNum, packageId, packageName, packagePrice, paymentTime, paymentAmount, paymentMethod,
     * serviceIds, serviceNames, openTimes, cancelTimes, consumptionMonth, monthlyConsumption,
     * isOverdue, overdueAmount, isSuspended, suspensionTime, resumptionTime, dataGenerateTime
     */
    public static UserBehavior parseFromCsv(String csvLine) {
        if (csvLine == null || csvLine.trim().isEmpty()) {
            return null;
        }
        
        // 使用split时限制分隔符数量，避免内容中的逗号影响
        String[] fields = csvLine.split(",", 19);
        if (fields.length < 19) {
            System.err.println("用户行为数据字段不足19个: " + csvLine);
            return null;
        }
        
        UserBehavior record = new UserBehavior();
        record.phoneNumber = getField(fields, 0);
        record.packageId = getField(fields, 1);
        record.packageName = getField(fields, 2);
        record.packagePrice = getField(fields, 3);
        record.paymentTime = getField(fields, 4);
        record.paymentAmount = getField(fields, 5);
        record.paymentMethod = getField(fields, 6);
        record.serviceIds = getField(fields, 7);
        record.serviceNames = getField(fields, 8);
        record.openTimes = getField(fields, 9);
        record.cancelTimes = getField(fields, 10);
        record.consumptionMonth = getField(fields, 11);
        record.monthlyConsumption = getField(fields, 12);
        record.isOverdue = getField(fields, 13);
        record.overdueAmount = getField(fields, 14);
        record.isSuspended = getField(fields, 15);
        record.suspensionTime = getField(fields, 16);
        record.resumptionTime = getField(fields, 17);
        record.dataGenerateTime = getField(fields, 18);
        
        return record;
    }
    
    private static String getField(String[] fields, int index) {
        if (index < fields.length) {
            String value = fields[index].trim();
            return "NULL".equals(value) || value.isEmpty() ? "" : value;
        }
        return "";
    }
    
    // Getters
    public String getPhoneNumber() { return phoneNumber; }
    public String getPackageId() { return packageId; }
    public String getPackageName() { return packageName; }
    public String getPackagePrice() { return packagePrice; }
    public String getPaymentTime() { return paymentTime; }
    public String getPaymentAmount() { return paymentAmount; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getServiceIds() { return serviceIds; }
    public String getServiceNames() { return serviceNames; }
    public String getOpenTimes() { return openTimes; }
    public String getCancelTimes() { return cancelTimes; }
    public String getConsumptionMonth() { return consumptionMonth; }
    public String getMonthlyConsumption() { return monthlyConsumption; }
    public String getIsOverdue() { return isOverdue; }
    public String getOverdueAmount() { return overdueAmount; }
    public String getIsSuspended() { return isSuspended; }
    public String getSuspensionTime() { return suspensionTime; }
    public String getResumptionTime() { return resumptionTime; }
    public String getDataGenerateTime() { return dataGenerateTime; }
    
    @Override
    public String toString() {
        return "UserBehavior{" +
                "phoneNumber='" + phoneNumber + '\'' +
                ", packageId='" + packageId + '\'' +
                ", packageName='" + packageName + '\'' +
                ", packagePrice='" + packagePrice + '\'' +
                ", paymentTime='" + paymentTime + '\'' +
                ", paymentAmount='" + paymentAmount + '\'' +
                ", paymentMethod='" + paymentMethod + '\'' +
                ", serviceIds='" + serviceIds + '\'' +
                ", serviceNames='" + serviceNames + '\'' +
                ", consumptionMonth='" + consumptionMonth + '\'' +
                ", monthlyConsumption='" + monthlyConsumption + '\'' +
                ", isOverdue='" + isOverdue + '\'' +
                ", overdueAmount='" + overdueAmount + '\'' +
                ", isSuspended='" + isSuspended + '\'' +
                ", dataGenerateTime='" + dataGenerateTime + '\'' +
                '}';
    }
}



