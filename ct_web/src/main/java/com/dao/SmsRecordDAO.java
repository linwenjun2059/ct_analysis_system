package com.dao;

import com.model.SmsAnalysisByPhoneTime;
import com.model.SmsRecordDetail;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 短信记录 DAO 接口
 */
public interface SmsRecordDAO {
    /**
     * 根据条件查询短信记录
     */
    List<SmsRecordDetail> querySmsRecords(@Param("phoneNum") String phoneNum,
                                          @Param("smsType") String smsType,
                                          @Param("startDate") Date startDate,
                                          @Param("endDate") Date endDate,
                                          @Param("status") String status,
                                          @Param("offset") Integer offset,
                                          @Param("limit") Integer limit);

    /**
     * 统计短信记录总数
     */
    int countSmsRecords(@Param("phoneNum") String phoneNum,
                        @Param("smsType") String smsType,
                        @Param("startDate") Date startDate,
                        @Param("endDate") Date endDate,
                        @Param("status") String status);

    /**
     * 获取短信分析数据（按手机号和时间维度）
     */
    List<SmsAnalysisByPhoneTime> getSmsAnalysis(@Param("phoneNum") String phoneNum,
                                                 @Param("startDate") Date startDate,
                                                 @Param("endDate") Date endDate,
                                                 @Param("timeDimension") String timeDimension);

    /**
     * 获取短信类型分布统计
     */
    List<Map<String, Object>> getSmsTypeDistribution(@Param("phoneNum") String phoneNum,
                                                      @Param("startDate") Date startDate,
                                                      @Param("endDate") Date endDate);

    /**
     * 获取短信长度分布统计
     */
    List<Map<String, Object>> getSmsLengthDistribution(@Param("phoneNum") String phoneNum,
                                                        @Param("startDate") Date startDate,
                                                        @Param("endDate") Date endDate);

    /**
     * 获取每日短信趋势
     */
    List<Map<String, Object>> getDailySmsTrend(@Param("phoneNum") String phoneNum,
                                                @Param("startDate") Date startDate,
                                                @Param("endDate") Date endDate);

    /**
     * 获取短信发送接收比例
     */
    List<Map<String, Object>> getSmsSendReceiveRatio(@Param("phoneNum") String phoneNum,
                                                      @Param("startDate") Date startDate,
                                                      @Param("endDate") Date endDate);
}

