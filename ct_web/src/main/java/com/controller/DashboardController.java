package com.controller;

import com.model.Result;
import com.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

/**
 * 数据总览 Controller
 */
@Controller
@RequestMapping("/dashboard")
public class DashboardController {

    @Autowired
    private DashboardService dashboardService;

    /**
     * 获取仪表盘数据
     */
    @RequestMapping("/getData")
    @ResponseBody
    public Result<Map<String, Object>> getDashboardData(
            @RequestParam(value = "statDate", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date statDate) {
        try {
            // 如果没有指定日期，使用当前日期
            if (statDate == null) {
                statDate = new Date();
            }

            Map<String, Object> data = dashboardService.getDashboardData(statDate);
            return Result.success(data);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("获取仪表盘数据失败: " + e.getMessage());
        }
    }
}

