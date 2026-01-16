package com.service.impl;

import com.dao.DashboardDAO;
import com.model.*;
import com.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 数据总览 Service 实现类
 */
@Service("dashboardService")
public class DashboardServiceImpl implements DashboardService {

    @Autowired
    private DashboardDAO dashboardDAO;

    @Override
    public Map<String, Object> getDashboardData(Date statDate) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 获取通话统计汇总
            CallStatisticsSummary callStats = dashboardDAO.getCallStatsByDate(statDate);
            if (callStats != null) {
                Map<String, Object> callStatsMap = new HashMap<>();
                callStatsMap.put("totalCalls", callStats.getTotalCalls());
                callStatsMap.put("avgDuration", callStats.getAvgDuration());
                callStatsMap.put("connectedCalls", callStats.getConnectedCalls());
                callStatsMap.put("unconnectedCalls", callStats.getUnconnectedCalls());
                callStatsMap.put("localCalls", callStats.getLocalCalls());
                callStatsMap.put("longCalls", callStats.getLongCalls());
                callStatsMap.put("internationalCalls", callStats.getInternationalCalls());
                callStatsMap.put("videoCalls", callStats.getVideoCalls());
                result.put("callStats", callStatsMap);
            }

            // 获取短信统计汇总
            SmsStatisticsSummary smsStats = dashboardDAO.getSmsStatsByDate(statDate);
            if (smsStats != null) {
                Map<String, Object> smsStatsMap = new HashMap<>();
                smsStatsMap.put("totalSms", smsStats.getTotalSms());
                smsStatsMap.put("textSms", smsStats.getTextSms());
                smsStatsMap.put("multimediaSms", smsStats.getMultimediaSms());
                smsStatsMap.put("systemSms", smsStats.getSystemSms());
                smsStatsMap.put("sentSms", smsStats.getSentSms());
                smsStatsMap.put("receivedSms", smsStats.getReceivedSms());
                smsStatsMap.put("unreadSms", smsStats.getUnreadSms());
                result.put("smsStats", smsStatsMap);
            }

            // 获取用户统计汇总
            UserStatisticsSummary userStats = dashboardDAO.getUserStatsByDate(statDate);
            if (userStats != null) {
                Map<String, Object> userStatsMap = new HashMap<>();
                userStatsMap.put("activeUserCount", userStats.getActiveUserCount());
                userStatsMap.put("newUserCount", userStats.getNewUserCount());
                userStatsMap.put("overdueUserCount", userStats.getOverdueUserCount());
                userStatsMap.put("suspendedUserCount", userStats.getSuspendedUserCount());
                result.put("userStats", userStatsMap);
            }

            // 获取小时通话分布
            List<CallHourlyDistribution> hourlyDistribution = dashboardDAO.getCallHourlyDistribution(statDate);
            result.put("hourlyDistribution", hourlyDistribution);

            // 获取地域通话分布（前10）
            List<CallRegionDistribution> regionDistribution = dashboardDAO.getCallRegionDistribution(statDate, "DESC", 10);
            result.put("regionDistribution", regionDistribution);

            // 获取通话类型统计
            Map<String, Object> callTypeStats = dashboardDAO.getCallTypeStats(statDate);
            result.put("callTypeStats", callTypeStats);

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("获取仪表盘数据失败: " + e.getMessage());
        }

        return result;
    }
}

