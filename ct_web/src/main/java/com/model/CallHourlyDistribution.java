package com.model;

import java.io.Serializable;
import java.util.Date;

/**
 * 通话时段分布表
 */
public class CallHourlyDistribution implements Serializable {
    private Integer id;
    private Date statDate;
    private Integer hourOfDay;
    private Integer callCount;
    private Date createTime;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Date getStatDate() {
        return statDate;
    }

    public void setStatDate(Date statDate) {
        this.statDate = statDate;
    }

    public Integer getHourOfDay() {
        return hourOfDay;
    }

    public void setHourOfDay(Integer hourOfDay) {
        this.hourOfDay = hourOfDay;
    }

    public Integer getCallCount() {
        return callCount;
    }

    public void setCallCount(Integer callCount) {
        this.callCount = callCount;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    @Override
    public String toString() {
        return "CallHourlyDistribution{" +
                "id=" + id +
                ", statDate=" + statDate +
                ", hourOfDay=" + hourOfDay +
                ", callCount=" + callCount +
                ", createTime=" + createTime +
                '}';
    }
}

