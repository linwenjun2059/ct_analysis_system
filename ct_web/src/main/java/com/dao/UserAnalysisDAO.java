package com.dao;

import com.model.UserBehaviorStatistics;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 用户分析 DAO 接口
 */
public interface UserAnalysisDAO {
    /**
     * 获取用户基本信息
     */
    Map<String, Object> getUserBasicInfo(@Param("phoneNum") String phoneNum,
                                          @Param("startDate") String startDate,
                                          @Param("endDate") String endDate);

    /**
     * 获取用户行为统计数据
     */
    List<UserBehaviorStatistics> getUserBehaviorStats(@Param("phoneNum") String phoneNum,
                                                       @Param("startMonth") String startMonth,
                                                       @Param("endMonth") String endMonth);

    /**
     * 获取套餐选择偏好统计
     */
    Map<String, Object> getPackagePreference(@Param("phoneNum") String phoneNum,
                                              @Param("startDate") Date startDate,
                                              @Param("endDate") Date endDate);

    /**
     * 获取缴费习惯分析
     */
    List<Map<String, Object>> getPaymentHabits(@Param("phoneNum") String phoneNum,
                                                @Param("months") Integer months);

    /**
     * 获取增值业务订购情况
     */
    List<Map<String, Object>> getValueAddedServices(@Param("phoneNum") String phoneNum);

    /**
     * 获取月度消费趋势
     */
    List<Map<String, Object>> getConsumptionTrend(@Param("phoneNum") String phoneNum,
                                                   @Param("months") Integer months);

    /**
     * 获取欠费/停机历史
     */
    List<Map<String, Object>> getOverdueHistory(@Param("phoneNum") String phoneNum);
}

