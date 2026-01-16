package com.controller;

import com.model.Result;
import com.service.CallRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Date;
import java.util.Map;

/**
 * 通话记录 Controller
 */
@Controller
@RequestMapping("/callRecord")
public class CallRecordController {

    @Autowired
    private CallRecordService callRecordService;

    /**
     * 查询通话记录列表
     */
    @RequestMapping("/query")
    @ResponseBody
    public Result<Map<String, Object>> queryCallRecords(
            @RequestParam(value = "phoneNum", required = false) String phoneNum,
            @RequestParam(value = "callType", required = false) String callType,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {
        try {
            Map<String, Object> data = callRecordService.queryCallRecords(
                    phoneNum, callType, startDate, endDate, status, page, pageSize);
            return Result.success(data);
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("查询通话记录失败: " + e.getMessage());
        }
    }

    /**
     * 获取通话分析数据
     */
    @RequestMapping("/analysis")
    @ResponseBody
    public Result<Map<String, Object>> getCallAnalysis(
            @RequestParam("phoneNum") String phoneNum,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate,
            @RequestParam(value = "timeDimension", defaultValue = "day") String timeDimension) {
        try {
            Map<String, Object> data = callRecordService.getCallAnalysis(
                    phoneNum, startDate, endDate, timeDimension);
            return Result.success(data);
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("获取通话分析数据失败: " + e.getMessage());
        }
    }
}

