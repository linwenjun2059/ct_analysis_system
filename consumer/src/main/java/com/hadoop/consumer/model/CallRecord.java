package com.hadoop.consumer.model;

/**
 * 通话记录数据模型
 * 格式：记录ID,主叫号码,被叫号码,通话类型,开始时间,时长,状态,地点,结束时间
 */
public class CallRecord {
    private String recordId;        // 记录ID (如: C20250408062512)
    private String caller;          // 主叫号码
    private String callee;          // 被叫号码
    private String callType;        // 通话类型 (local/international/video)
    private String startTime;       // 开始时间
    private String duration;        // 时长（秒）
    private String status;          // 状态 (connected/unconnected)
    private String location;        // 地点
    private String endTime;         // 结束时间
    
    public CallRecord() {}
    
    /**
     * 从CSV行解析通话记录
     */
    public static CallRecord parseFromCsv(String csvLine) {
        String[] fields = csvLine.split(",");
        if (fields.length < 9) {
            return null;
        }
        
        CallRecord record = new CallRecord();
        record.recordId = fields[0].trim();
        record.caller = fields[1].trim();
        record.callee = fields[2].trim();
        record.callType = fields[3].trim();
        record.startTime = fields[4].trim();
        record.duration = fields[5].trim();
        record.status = fields[6].trim();
        record.location = fields[7].trim();
        record.endTime = fields[8].trim();
        
        return record;
    }
    
    // Getters
    public String getRecordId() { return recordId; }
    public String getCaller() { return caller; }
    public String getCallee() { return callee; }
    public String getCallType() { return callType; }
    public String getStartTime() { return startTime; }
    public String getDuration() { return duration; }
    public String getStatus() { return status; }
    public String getLocation() { return location; }
    public String getEndTime() { return endTime; }
    
    @Override
    public String toString() {
        return "CallRecord{" +
                "recordId='" + recordId + '\'' +
                ", caller='" + caller + '\'' +
                ", callee='" + callee + '\'' +
                ", callType='" + callType + '\'' +
                ", startTime='" + startTime + '\'' +
                ", duration='" + duration + '\'' +
                ", status='" + status + '\'' +
                ", location='" + location + '\'' +
                '}';
    }
}



