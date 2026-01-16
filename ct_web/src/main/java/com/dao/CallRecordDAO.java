package com.dao;

import com.model.CallAnalysisByPhoneTime;
import com.model.CallRecordDetail;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 通话记录 DAO 接口
 */
public interface CallRecordDAO {
    /**
     * 根据条件查询通话记录
     */
    List<CallRecordDetail> queryCallRecords(@Param("phoneNum") String phoneNum,
                                             @Param("callType") String callType,
                                             @Param("startDate") Date startDate,
                                             @Param("endDate") Date endDate,
                                             @Param("status") String status,
                                             @Param("offset") Integer offset,
                                             @Param("limit") Integer limit);

    /**
     * 统计通话记录总数
     */
    int countCallRecords(@Param("phoneNum") String phoneNum,
                         @Param("callType") String callType,
                         @Param("startDate") Date startDate,
                         @Param("endDate") Date endDate,
                         @Param("status") String status);

    /**
     * 获取通话分析数据（按手机号和时间维度）
     */
    List<CallAnalysisByPhoneTime> getCallAnalysis(@Param("phoneNum") String phoneNum,
                                                   @Param("startDate") Date startDate,
                                                   @Param("endDate") Date endDate,
                                                   @Param("timeDimension") String timeDimension);

    /**
     * 获取通话类型分布统计
     */
    List<Map<String, Object>> getCallTypeDistribution(@Param("phoneNum") String phoneNum,
                                                       @Param("startDate") Date startDate,
                                                       @Param("endDate") Date endDate);

    /**
     * 获取通话时长分布统计
     */
    List<Map<String, Object>> getCallDurationDistribution(@Param("phoneNum") String phoneNum,
                                                           @Param("startDate") Date startDate,
                                                           @Param("endDate") Date endDate);

    /**
     * 获取每日通话趋势
     */
    List<Map<String, Object>> getDailyCallTrend(@Param("phoneNum") String phoneNum,
                                                 @Param("startDate") Date startDate,
                                                 @Param("endDate") Date endDate);
}

