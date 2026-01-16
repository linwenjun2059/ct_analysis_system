package com.dao;

import com.model.CallHourlyDistribution;
import com.model.CallRegionDistribution;
import com.model.CallStatisticsSummary;
import com.model.SmsStatisticsSummary;
import com.model.UserStatisticsSummary;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 数据总览 DAO 接口
 */
public interface DashboardDAO {
    /**
     * 获取指定日期的通话统计汇总
     */
    CallStatisticsSummary getCallStatsByDate(@Param("statDate") Date statDate);

    /**
     * 获取指定日期的短信统计汇总
     */
    SmsStatisticsSummary getSmsStatsByDate(@Param("statDate") Date statDate);

    /**
     * 获取指定日期的用户统计汇总
     */
    UserStatisticsSummary getUserStatsByDate(@Param("statDate") Date statDate);

    /**
     * 获取指定日期的小时通话分布
     */
    List<CallHourlyDistribution> getCallHourlyDistribution(@Param("statDate") Date statDate);

    /**
     * 获取指定日期的地域通话分布（支持排序和限制）
     */
    List<CallRegionDistribution> getCallRegionDistribution(@Param("statDate") Date statDate,
                                                             @Param("orderBy") String orderBy,
                                                             @Param("limit") Integer limit);

    /**
     * 获取指定日期的通话类型统计
     */
    Map<String, Object> getCallTypeStats(@Param("statDate") Date statDate);
}

