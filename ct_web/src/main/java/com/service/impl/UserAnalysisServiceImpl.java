package com.service.impl;

import com.dao.UserAnalysisDAO;
import com.model.UserBehaviorStatistics;
import com.service.UserAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 用户分析 Service 实现类
 */
@Service("userAnalysisService")
public class UserAnalysisServiceImpl implements UserAnalysisService {

    @Autowired
    private UserAnalysisDAO userAnalysisDAO;

    @Override
    public Map<String, Object> getUserAnalysisData(String phoneNum, Date startDate,
                                                    Date endDate, Integer months) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 参数校验
            if (phoneNum == null || phoneNum.trim().isEmpty()) {
                throw new IllegalArgumentException("手机号不能为空");
            }

            // 设置默认月份数
            if (months == null || months < 1) {
                months = 12;
            }

            // 获取用户基本信息
            String startDateStr = null;
            String endDateStr = null;
            if (startDate != null) {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd");
                startDateStr = sdf.format(startDate);
            }
            if (endDate != null) {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd");
                endDateStr = sdf.format(endDate);
            }
            Map<String, Object> basicInfo = userAnalysisDAO.getUserBasicInfo(phoneNum, startDateStr, endDateStr);

            // 计算开始和结束月份
            Calendar cal = Calendar.getInstance();
            String endMonth = String.format("%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);
            cal.add(Calendar.MONTH, -months);
            String startMonth = String.format("%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1);

            // 获取用户行为统计数据
            List<UserBehaviorStatistics> behaviorStats = userAnalysisDAO.getUserBehaviorStats(
                    phoneNum, startMonth, endMonth);

            // 获取套餐选择偏好
            Map<String, Object> packagePreference = userAnalysisDAO.getPackagePreference(
                    phoneNum, startDate, endDate);

            // 获取缴费习惯分析
            List<Map<String, Object>> paymentHabits = userAnalysisDAO.getPaymentHabits(phoneNum, months);

            // 获取增值业务订购情况
            List<Map<String, Object>> valueAddedServices = userAnalysisDAO.getValueAddedServices(phoneNum);

            // 获取月度消费趋势
            List<Map<String, Object>> consumptionTrend = userAnalysisDAO.getConsumptionTrend(phoneNum, months);

            // 获取欠费/停机历史
            List<Map<String, Object>> overdueHistory = userAnalysisDAO.getOverdueHistory(phoneNum);

            // 构建返回结果
            result.put("basicInfo", basicInfo);
            result.put("behaviorStats", behaviorStats);
            result.put("packagePreference", packagePreference);
            result.put("paymentHabits", paymentHabits);
            result.put("valueAddedServices", valueAddedServices);
            result.put("consumptionTrend", consumptionTrend);
            result.put("overdueHistory", overdueHistory);

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("获取用户分析数据失败: " + e.getMessage());
        }

        return result;
    }
}

