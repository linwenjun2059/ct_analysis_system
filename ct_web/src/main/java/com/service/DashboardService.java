package com.service;

import java.util.Date;
import java.util.Map;

/**
 * 数据总览 Service 接口
 */
public interface DashboardService {
    /**
     * 获取指定日期的仪表盘数据
     */
    Map<String, Object> getDashboardData(Date statDate);
}

