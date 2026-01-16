package com.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 通话地域分布表
 */
public class CallRegionDistribution implements Serializable {
    private Integer id;
    private Date statDate;
    private String region;
    private Integer callCount;
    private BigDecimal proportion;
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

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public Integer getCallCount() {
        return callCount;
    }

    public void setCallCount(Integer callCount) {
        this.callCount = callCount;
    }

    public BigDecimal getProportion() {
        return proportion;
    }

    public void setProportion(BigDecimal proportion) {
        this.proportion = proportion;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    @Override
    public String toString() {
        return "CallRegionDistribution{" +
                "id=" + id +
                ", statDate=" + statDate +
                ", region='" + region + '\'' +
                ", callCount=" + callCount +
                ", proportion=" + proportion +
                ", createTime=" + createTime +
                '}';
    }
}

