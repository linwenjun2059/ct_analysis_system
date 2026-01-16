package com.model;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户统计汇总表
 */
public class UserStatisticsSummary implements Serializable {
    private Date statDate;
    private Integer activeUserCount;
    private Integer newUserCount;
    private Integer overdueUserCount;
    private Integer suspendedUserCount;
    private Date updateTime;

    public Date getStatDate() {
        return statDate;
    }

    public void setStatDate(Date statDate) {
        this.statDate = statDate;
    }

    public Integer getActiveUserCount() {
        return activeUserCount;
    }

    public void setActiveUserCount(Integer activeUserCount) {
        this.activeUserCount = activeUserCount;
    }

    public Integer getNewUserCount() {
        return newUserCount;
    }

    public void setNewUserCount(Integer newUserCount) {
        this.newUserCount = newUserCount;
    }

    public Integer getOverdueUserCount() {
        return overdueUserCount;
    }

    public void setOverdueUserCount(Integer overdueUserCount) {
        this.overdueUserCount = overdueUserCount;
    }

    public Integer getSuspendedUserCount() {
        return suspendedUserCount;
    }

    public void setSuspendedUserCount(Integer suspendedUserCount) {
        this.suspendedUserCount = suspendedUserCount;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    @Override
    public String toString() {
        return "UserStatisticsSummary{" +
                "statDate=" + statDate +
                ", activeUserCount=" + activeUserCount +
                ", newUserCount=" + newUserCount +
                ", overdueUserCount=" + overdueUserCount +
                ", suspendedUserCount=" + suspendedUserCount +
                ", updateTime=" + updateTime +
                '}';
    }
}

