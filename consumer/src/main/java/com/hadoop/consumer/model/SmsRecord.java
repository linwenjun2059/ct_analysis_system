package com.hadoop.consumer.model;

/**
 * 短信记录数据模型
 * 格式：记录ID,发送号码,接收号码,短信类型,时间,内容,状态,地点,创建时间
 */
public class SmsRecord {
    private String recordId;        // 记录ID (如: S20250817160727)
    private String sender;          // 发送号码
    private String receiver;        // 接收号码
    private String smsType;         // 短信类型 (text/multimedia/system)
    private String sendTime;        // 发送时间
    private String content;         // 短信内容
    private String status;          // 状态 (sent/received/unread)
    private String location;        // 地点
    private String createTime;      // 创建时间
    
    public SmsRecord() {}
    
    /**
     * 从CSV行解析短信记录
     */
    public static SmsRecord parseFromCsv(String csvLine) {
        String[] fields = csvLine.split(",", 9); // 限制分割次数，避免内容中的逗号影响
        if (fields.length < 9) {
            return null;
        }
        
        SmsRecord record = new SmsRecord();
        record.recordId = fields[0].trim();
        record.sender = fields[1].trim();
        record.receiver = fields[2].trim();
        record.smsType = fields[3].trim();
        record.sendTime = fields[4].trim();
        record.content = fields[5].trim();
        record.status = fields[6].trim();
        record.location = fields[7].trim();
        record.createTime = fields[8].trim();
        
        return record;
    }
    
    // Getters
    public String getRecordId() { return recordId; }
    public String getSender() { return sender; }
    public String getReceiver() { return receiver; }
    public String getSmsType() { return smsType; }
    public String getSendTime() { return sendTime; }
    public String getContent() { return content; }
    public String getStatus() { return status; }
    public String getLocation() { return location; }
    public String getCreateTime() { return createTime; }
    
    @Override
    public String toString() {
        return "SmsRecord{" +
                "recordId='" + recordId + '\'' +
                ", sender='" + sender + '\'' +
                ", receiver='" + receiver + '\'' +
                ", smsType='" + smsType + '\'' +
                ", sendTime='" + sendTime + '\'' +
                ", status='" + status + '\'' +
                ", location='" + location + '\'' +
                '}';
    }
}



