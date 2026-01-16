package com.service;

import java.util.Date;
import java.util.Map;

/**
 * 通话记录 Service 接口
 */
public interface CallRecordService {
    /**
     * 查询通话记录列表
     */
    Map<String, Object> queryCallRecords(String phoneNum, String callType, 
                                         Date startDate, Date endDate, 
                                         String status, Integer page, Integer pageSize);

    /**
     * 获取通话记录分析数据
     */
    Map<String, Object> getCallAnalysis(String phoneNum, Date startDate, 
                                        Date endDate, String timeDimension);
}

