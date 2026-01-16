package com.controller;

import com.model.Result;
import com.service.UserAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Date;
import java.util.Map;

/**
 * 用户分析 Controller
 */
@Controller
@RequestMapping("/userAnalysis")
public class UserAnalysisController {

    @Autowired
    private UserAnalysisService userAnalysisService;

    /**
     * 获取用户分析数据
     */
    @RequestMapping("/getData")
    @ResponseBody
    public Result<Map<String, Object>> getUserAnalysisData(
            @RequestParam("phoneNum") String phoneNum,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate,
            @RequestParam(value = "months", defaultValue = "12") Integer months) {
        try {
            Map<String, Object> data = userAnalysisService.getUserAnalysisData(
                    phoneNum, startDate, endDate, months);
            return Result.success(data);
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("获取用户分析数据失败: " + e.getMessage());
        }
    }
}

