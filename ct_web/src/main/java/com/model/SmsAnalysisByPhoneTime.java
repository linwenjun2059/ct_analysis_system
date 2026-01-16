package com.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 按手机号和时间维度的短信分析表
 */
public class SmsAnalysisByPhoneTime implements Serializable {
    private Integer id;
    private String phoneNum;
    private String senderOrReceiver;
    private String timeDimension;
    private String timeValue;
    private String smsType;
    private Integer totalCount;
    private Integer sentCount;
    private Integer receivedCount;
    private Integer unreadCount;
    private Integer totalWords;
    private BigDecimal avgWords;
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

    public String getSenderOrReceiver() {
        return senderOrReceiver;
    }

    public void setSenderOrReceiver(String senderOrReceiver) {
        this.senderOrReceiver = senderOrReceiver;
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

    public String getSmsType() {
        return smsType;
    }

    public void setSmsType(String smsType) {
        this.smsType = smsType;
    }

    public Integer getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(Integer totalCount) {
        this.totalCount = totalCount;
    }

    public Integer getSentCount() {
        return sentCount;
    }

    public void setSentCount(Integer sentCount) {
        this.sentCount = sentCount;
    }

    public Integer getReceivedCount() {
        return receivedCount;
    }

    public void setReceivedCount(Integer receivedCount) {
        this.receivedCount = receivedCount;
    }

    public Integer getUnreadCount() {
        return unreadCount;
    }

    public void setUnreadCount(Integer unreadCount) {
        this.unreadCount = unreadCount;
    }

    public Integer getTotalWords() {
        return totalWords;
    }

    public void setTotalWords(Integer totalWords) {
        this.totalWords = totalWords;
    }

    public BigDecimal getAvgWords() {
        return avgWords;
    }

    public void setAvgWords(BigDecimal avgWords) {
        this.avgWords = avgWords;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    @Override
    public String toString() {
        return "SmsAnalysisByPhoneTime{" +
                "id=" + id +
                ", phoneNum='" + phoneNum + '\'' +
                ", senderOrReceiver='" + senderOrReceiver + '\'' +
                ", timeDimension='" + timeDimension + '\'' +
                ", timeValue='" + timeValue + '\'' +
                ", smsType='" + smsType + '\'' +
                ", totalCount=" + totalCount +
                ", sentCount=" + sentCount +
                ", receivedCount=" + receivedCount +
                ", unreadCount=" + unreadCount +
                ", totalWords=" + totalWords +
                ", avgWords=" + avgWords +
                ", createTime=" + createTime +
                '}';
    }
}

