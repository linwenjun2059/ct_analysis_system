package com.model;

import java.io.Serializable;
import java.util.Date;

/**
 * 短信记录详情表
 */
public class SmsRecordDetail implements Serializable {
    private String smsId;
    private String senderNumber;
    private String receiverNumber;
    private String smsType;
    private Date sendTime;
    private String content;
    private String contentPreview;
    private String status;
    private String region;
    private Date timestamp;
    private Date createTime;

    public String getSmsId() {
        return smsId;
    }

    public void setSmsId(String smsId) {
        this.smsId = smsId;
    }

    public String getSenderNumber() {
        return senderNumber;
    }

    public void setSenderNumber(String senderNumber) {
        this.senderNumber = senderNumber;
    }

    public String getReceiverNumber() {
        return receiverNumber;
    }

    public void setReceiverNumber(String receiverNumber) {
        this.receiverNumber = receiverNumber;
    }

    public String getSmsType() {
        return smsType;
    }

    public void setSmsType(String smsType) {
        this.smsType = smsType;
    }

    public Date getSendTime() {
        return sendTime;
    }

    public void setSendTime(Date sendTime) {
        this.sendTime = sendTime;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getContentPreview() {
        return contentPreview;
    }

    public void setContentPreview(String contentPreview) {
        this.contentPreview = contentPreview;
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
        return "SmsRecordDetail{" +
                "smsId='" + smsId + '\'' +
                ", senderNumber='" + senderNumber + '\'' +
                ", receiverNumber='" + receiverNumber + '\'' +
                ", smsType='" + smsType + '\'' +
                ", sendTime=" + sendTime +
                ", content='" + content + '\'' +
                ", contentPreview='" + contentPreview + '\'' +
                ", status='" + status + '\'' +
                ", region='" + region + '\'' +
                ", timestamp=" + timestamp +
                ", createTime=" + createTime +
                '}';
    }
}

