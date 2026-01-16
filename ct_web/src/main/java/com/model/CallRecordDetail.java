package com.model;

import java.io.Serializable;
import java.util.Date;

/**
 * 通话记录详情表
 */
public class CallRecordDetail implements Serializable {
    private String callId;
    private String callerNumber;
    private String calleeNumber;
    private String callType;
    private Date callTime;
    private Integer duration;
    private String durationStr;
    private String status;
    private String region;
    private Date timestamp;
    private Date createTime;

    public String getCallId() {
        return callId;
    }

    public void setCallId(String callId) {
        this.callId = callId;
    }

    public String getCallerNumber() {
        return callerNumber;
    }

    public void setCallerNumber(String callerNumber) {
        this.callerNumber = callerNumber;
    }

    public String getCalleeNumber() {
        return calleeNumber;
    }

    public void setCalleeNumber(String calleeNumber) {
        this.calleeNumber = calleeNumber;
    }

    public String getCallType() {
        return callType;
    }

    public void setCallType(String callType) {
        this.callType = callType;
    }

    public Date getCallTime() {
        return callTime;
    }

    public void setCallTime(Date callTime) {
        this.callTime = callTime;
    }

    public Integer getDuration() {
        return duration;
    }

    public void setDuration(Integer duration) {
        this.duration = duration;
    }

    public String getDurationStr() {
        return durationStr;
    }

    public void setDurationStr(String durationStr) {
        this.durationStr = durationStr;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public Date getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Date timestamp) {
        this.timestamp = timestamp;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    @Override
    public String toString() {
        return "CallRecordDetail{" +
                "callId='" + callId + '\'' +
                ", callerNumber='" + callerNumber + '\'' +
                ", calleeNumber='" + calleeNumber + '\'' +
                ", callType='" + callType + '\'' +
                ", callTime=" + callTime +
                ", duration=" + duration +
                ", durationStr='" + durationStr + '\'' +
                ", status='" + status + '\'' +
                ", region='" + region + '\'' +
                ", timestamp=" + timestamp +
                ", createTime=" + createTime +
                '}';
    }
}

