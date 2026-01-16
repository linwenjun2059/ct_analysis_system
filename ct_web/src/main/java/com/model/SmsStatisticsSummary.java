package com.model;

import java.io.Serializable;
import java.util.Date;

/**
 * 短信统计汇总表
 */
public class SmsStatisticsSummary implements Serializable {
    private Date statDate;
    private Integer totalSms;
    private Integer textSms;
    private Integer multimediaSms;
    private Integer systemSms;
    private Integer sentSms;
    private Integer receivedSms;
    private Integer unreadSms;
    private Date updateTime;

    public Date getStatDate() {
        return statDate;
    }

    public void setStatDate(Date statDate) {
        this.statDate = statDate;
    }

    public Integer getTotalSms() {
        return totalSms;
    }

    public void setTotalSms(Integer totalSms) {
        this.totalSms = totalSms;
    }

    public Integer getTextSms() {
        return textSms;
    }

    public void setTextSms(Integer textSms) {
        this.textSms = textSms;
    }

    public Integer getMultimediaSms() {
        return multimediaSms;
    }

    public void setMultimediaSms(Integer multimediaSms) {
        this.multimediaSms = multimediaSms;
    }

    public Integer getSystemSms() {
        return systemSms;
    }

    public void setSystemSms(Integer systemSms) {
        this.systemSms = systemSms;
    }

    public Integer getSentSms() {
        return sentSms;
    }

    public void setSentSms(Integer sentSms) {
        this.sentSms = sentSms;
    }

    public Integer getReceivedSms() {
        return receivedSms;
    }

    public void setReceivedSms(Integer receivedSms) {
        this.receivedSms = receivedSms;
    }

    public Integer getUnreadSms() {
        return unreadSms;
    }

    public void setUnreadSms(Integer unreadSms) {
        this.unreadSms = unreadSms;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    @Override
    public String toString() {
        return "SmsStatisticsSummary{" +
                "statDate=" + statDate +
                ", totalSms=" + totalSms +
                ", textSms=" + textSms +
                ", multimediaSms=" + multimediaSms +
                ", systemSms=" + systemSms +
                ", sentSms=" + sentSms +
                ", receivedSms=" + receivedSms +
                ", unreadSms=" + unreadSms +
                ", updateTime=" + updateTime +
                '}';
    }
}

