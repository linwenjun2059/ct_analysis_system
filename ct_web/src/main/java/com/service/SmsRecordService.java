package com.service;

import java.util.Date;
import java.util.Map;

/**
 * 短信记录 Service 接口
 */
public interface SmsRecordService {
    /**
     * 查询短信记录列表
     */
    Map<String, Object> querySmsRecords(String phoneNum, String smsType, 
                                        Date startDate, Date endDate, 
                                        String status, Integer page, Integer pageSize);

    /**
     * 获取短信记录分析数据
     */
    Map<String, Object> getSmsAnalysis(String phoneNum, Date startDate, 
                                       Date endDate, String timeDimension);
}

