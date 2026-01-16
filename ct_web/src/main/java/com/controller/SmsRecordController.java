package com.controller;

import com.model.Result;
import com.service.SmsRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Date;
import java.util.Map;

/**
 * 短信记录 Controller
 */
@Controller
@RequestMapping("/smsRecord")
public class SmsRecordController {

    @Autowired
    private SmsRecordService smsRecordService;

    /**
     * 查询短信记录列表
     */
    @RequestMapping("/query")
    @ResponseBody
    public Result<Map<String, Object>> querySmsRecords(
            @RequestParam(value = "phoneNum", required = false) String phoneNum,
            @RequestParam(value = "smsType", required = false) String smsType,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        try {
            Map<String, Object> data = smsRecordService.querySmsRecords(
                    phoneNum, smsType, startDate, endDate, status, page, pageSize);
            return Result.success(data);
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("查询短信记录失败: " + e.getMessage());
        }
    }

    /**
     * 获取短信分析数据
     */
    @RequestMapping("/analysis")
    @ResponseBody
    public Result<Map<String, Object>> getSmsAnalysis(
            @RequestParam("phoneNum") String phoneNum,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate,
            @RequestParam(value = "timeDimension", defaultValue = "day") String timeDimension) {
        try {
            Map<String, Object> data = smsRecordService.getSmsAnalysis(
                    phoneNum, startDate, endDate, timeDimension);
            return Result.success(data);
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("获取短信分析数据失败: " + e.getMessage());
        }
    }
}

