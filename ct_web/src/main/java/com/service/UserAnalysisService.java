package com.service;

import java.util.Date;
import java.util.Map;

/**
 * 用户分析 Service 接口
 */
public interface UserAnalysisService {
    /**
     * 获取用户分析数据
     */
    Map<String, Object> getUserAnalysisData(String phoneNum, Date startDate, 
                                            Date endDate, Integer months);
}

