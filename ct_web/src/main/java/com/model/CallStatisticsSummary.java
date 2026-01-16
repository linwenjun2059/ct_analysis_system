package com.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 通话统计汇总表
 */
public class CallStatisticsSummary implements Serializable {
    private Date statDate;
    private Integer totalCalls;
    private BigDecimal avgDuration;
    private Integer connectedCalls;
    private Integer unconnectedCalls;
    private Integer localCalls;
    private Integer longCalls;
    private Integer internationalCalls;
    private Integer videoCalls;
    private Date updateTime;

    public Date getStatDate() {
        return statDate;
    }

    public void setStatDate(Date statDate) {
        this.statDate = statDate;
    }

    public Integer getTotalCalls() {
        return totalCalls;
    }

    public void setTotalCalls(Integer totalCalls) {
        this.totalCalls = totalCalls;
    }

    public BigDecimal getAvgDuration() {
        return avgDuration;
    }

    public void setAvgDuration(BigDecimal avgDuration) {
        this.avgDuration = avgDuration;
    }

    public Integer getConnectedCalls() {
        return connectedCalls;
    }

    public void setConnectedCalls(Integer connectedCalls) {
        this.connectedCalls = connectedCalls;
    }

    public Integer getUnconnectedCalls() {
        return unconnectedCalls;
    }

    public void setUnconnectedCalls(Integer unconnectedCalls) {
        this.unconnectedCalls = unconnectedCalls;
    }

    public Integer getLocalCalls() {
        return localCalls;
    }

    public void setLocalCalls(Integer localCalls) {
        this.localCalls = localCalls;
    }

    public Integer getLongCalls() {
        return longCalls;
    }

    public void setLongCalls(Integer longCalls) {
        this.longCalls = longCalls;
    }

    public Integer getInternationalCalls() {
        return internationalCalls;
    }

    public void setInternationalCalls(Integer internationalCalls) {
        this.internationalCalls = internationalCalls;
    }

    public Integer getVideoCalls() {
        return videoCalls;
    }

    public void setVideoCalls(Integer videoCalls) {
        this.videoCalls = videoCalls;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    @Override
    public String toString() {
        return "CallStatisticsSummary{" +
                "statDate=" + statDate +
                ", totalCalls=" + totalCalls +
                ", avgDuration=" + avgDuration +
                ", connectedCalls=" + connectedCalls +
                ", unconnectedCalls=" + unconnectedCalls +
                ", localCalls=" + localCalls +
                ", longCalls=" + longCalls +
                ", internationalCalls=" + internationalCalls +
                ", videoCalls=" + videoCalls +
                ", updateTime=" + updateTime +
                '}';
    }
}

