package com.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 用户行为统计表
 */
public class UserBehaviorStatistics implements Serializable {
    private Integer id;
    private String phoneNum;
    private String statMonth;
    private String packageId;
    private String packageName;
    private BigDecimal packagePrice;
    private BigDecimal monthlyConsumption;
    private Integer valueAddedServiceCount;
    private Integer isOverdue;
    private BigDecimal overdueAmount;
    private Integer isSuspended;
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

    public String getStatMonth() {
        return statMonth;
    }

    public void setStatMonth(String statMonth) {
        this.statMonth = statMonth;
    }

    public String getPackageId() {
        return packageId;
    }

    public void setPackageId(String packageId) {
        this.packageId = packageId;
    }

    public String getPackageName() {
        return packageName;
    }

    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    public BigDecimal getPackagePrice() {
        return packagePrice;
    }

    public void setPackagePrice(BigDecimal packagePrice) {
        this.packagePrice = packagePrice;
    }

    public BigDecimal getMonthlyConsumption() {
        return monthlyConsumption;
    }

    public void setMonthlyConsumption(BigDecimal monthlyConsumption) {
        this.monthlyConsumption = monthlyConsumption;
    }

    public Integer getValueAddedServiceCount() {
        return valueAddedServiceCount;
    }

    public void setValueAddedServiceCount(Integer valueAddedServiceCount) {
        this.valueAddedServiceCount = valueAddedServiceCount;
    }

    public Integer getIsOverdue() {
        return isOverdue;
    }

    public void setIsOverdue(Integer isOverdue) {
        this.isOverdue = isOverdue;
    }

    public BigDecimal getOverdueAmount() {
        return overdueAmount;
    }

    public void setOverdueAmount(BigDecimal overdueAmount) {
        this.overdueAmount = overdueAmount;
    }

    public Integer getIsSuspended() {
        return isSuspended;
    }

    public void setIsSuspended(Integer isSuspended) {
        this.isSuspended = isSuspended;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    @Override
    public String toString() {
        return "UserBehaviorStatistics{" +
                "id=" + id +
                ", phoneNum='" + phoneNum + '\'' +
                ", statMonth='" + statMonth + '\'' +
                ", packageId='" + packageId + '\'' +
                ", packageName='" + packageName + '\'' +
                ", packagePrice=" + packagePrice +
                ", monthlyConsumption=" + monthlyConsumption +
                ", valueAddedServiceCount=" + valueAddedServiceCount +
                ", isOverdue=" + isOverdue +
                ", overdueAmount=" + overdueAmount +
                ", isSuspended=" + isSuspended +
                ", createTime=" + createTime +
                '}';
    }
}

