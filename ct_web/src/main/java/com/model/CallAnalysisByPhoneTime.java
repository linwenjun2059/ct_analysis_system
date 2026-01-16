package com.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 按手机号和时间维度的通话分析表
 */
public class CallAnalysisByPhoneTime implements Serializable {
    private Integer id;
    private String phoneNum;
    private String callerOrCallee;
    private String timeDimension;
    private String timeValue;
    private String callType;
    private Integer totalCount;
    private Integer connectedCount;
    private Integer unconnectedCount;
    private Integer duration01;
    private Integer duration13;
    private Integer duration35;
    private Integer duration510;
    private Integer duration10plus;
    private Integer totalDuration;
    private BigDecimal avgDuration;
    private Date createTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getPhoneNum() {
        return phoneNum;
    }

    public void setPhoneNum(String phoneNum) {
        this.phoneNum = phoneNum;
    }

    public String getCallerOrCallee() {
        return callerOrCallee;
    }

    public void setCallerOrCallee(String callerOrCallee) {
        this.callerOrCallee = callerOrCallee;
    }

    public String getTimeDimension() {
        return timeDimension;
    }

    public void setTimeDimension(String timeDimension) {
        this.timeDimension = timeDimension;
    }

    public String getTimeValue() {
        return timeValue;
    }

    public void setTimeValue(String timeValue) {
        this.timeValue = timeValue;
    }

    public String getCallType() {
        return callType;
    }

    public void setCallType(String callType) {
        this.callType = callType;
    }

    public Integer getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(Integer totalCount) {
        this.totalCount = totalCount;
    }

    public Integer getConnectedCount() {
        return connectedCount;
    }

    public void setConnectedCount(Integer connectedCount) {
        this.connectedCount = connectedCount;
    }

    public Integer getUnconnectedCount() {
        return unconnectedCount;
    }

    public void setUnconnectedCount(Integer unconnectedCount) {
        this.unconnectedCount = unconnectedCount;
    }

    public Integer getDuration01() {
        return duration01;
    }

    public void setDuration01(Integer duration01) {
        this.duration01 = duration01;
    }

    public Integer getDuration13() {
        return duration13;
    }

    public void setDuration13(Integer duration13) {
        this.duration13 = duration13;
    }

    public Integer getDuration35() {
        return duration35;
    }

    public void setDuration35(Integer duration35) {
        this.duration35 = duration35;
    }

    public Integer getDuration510() {
        return duration510;
    }

    public void setDuration510(Integer duration510) {
        this.duration510 = duration510;
    }

    public Integer getDuration10plus() {
        return duration10plus;
    }

    public void setDuration10plus(Integer duration10plus) {
        this.duration10plus = duration10plus;
    }

    public Integer getTotalDuration() {
        return totalDuration;
    }

    public void setTotalDuration(Integer totalDuration) {
        this.totalDuration = totalDuration;
    }

    public BigDecimal getAvgDuration() {
        return avgDuration;
    }

    public void setAvgDuration(BigDecimal avgDuration) {
        this.avgDuration = avgDuration;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    @Override
    public String toString() {
        return "CallAnalysisByPhoneTime{" +
                "id=" + id +
                ", phoneNum='" + phoneNum + '\'' +
                ", callerOrCallee='" + callerOrCallee + '\'' +
                ", timeDimension='" + timeDimension + '\'' +
                ", timeValue='" + timeValue + '\'' +
                ", callType='" + callType + '\'' +
                ", totalCount=" + totalCount +
                ", connectedCount=" + connectedCount +
                ", unconnectedCount=" + unconnectedCount +
                ", duration01=" + duration01 +
                ", duration13=" + duration13 +
                ", duration35=" + duration35 +
                ", duration510=" + duration510 +
                ", duration10plus=" + duration10plus +
                ", totalDuration=" + totalDuration +
                ", avgDuration=" + avgDuration +
                ", createTime=" + createTime +
                '}';
    }
}

