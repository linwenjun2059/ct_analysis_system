package com.service.impl;

import com.dao.CallRecordDAO;
import com.model.CallAnalysisByPhoneTime;
import com.model.CallRecordDetail;
import com.service.CallRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 通话记录 Service 实现类
 */
@Service("callRecordService")
public class CallRecordServiceImpl implements CallRecordService {

    @Autowired
    private CallRecordDAO callRecordDAO;

    @Override
    public Map<String, Object> queryCallRecords(String phoneNum, String callType,
                                                 Date startDate, Date endDate,
                                                 String status, Integer page, Integer pageSize) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 设置默认分页参数
            if (page == null || page < 1) {
                page = 1;
            }
            if (pageSize == null || pageSize < 1) {
                pageSize = 10;
            }

            // 计算偏移量
            int offset = (page - 1) * pageSize;

            // 查询记录列表（phoneNum可以为null，表示查询所有记录）
            List<CallRecordDetail> records = callRecordDAO.queryCallRecords(
                    phoneNum, callType, startDate, endDate, status, offset, pageSize);

            // 查询总数
            int total = callRecordDAO.countCallRecords(
                    phoneNum, callType, startDate, endDate, status);

            // 构建返回结果
            result.put("records", records);
            result.put("total", total);
            result.put("page", page);
            result.put("pageSize", pageSize);
            result.put("totalPages", (int) Math.ceil((double) total / pageSize));

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("查询通话记录失败: " + e.getMessage());
        }

        return result;
    }

    @Override
    public Map<String, Object> getCallAnalysis(String phoneNum, Date startDate,
                                                Date endDate, String timeDimension) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 参数校验
            if (phoneNum == null || phoneNum.trim().isEmpty()) {
                throw new IllegalArgumentException("手机号不能为空");
            }

            // 设置默认时间维度
            if (timeDimension == null || timeDimension.trim().isEmpty()) {
                timeDimension = "day";
            }

            // 获取通话分析数据
            List<CallAnalysisByPhoneTime> analysisData = callRecordDAO.getCallAnalysis(
                    phoneNum, startDate, endDate, timeDimension);

            // 获取通话类型分布
            List<Map<String, Object>> typeDistribution = callRecordDAO.getCallTypeDistribution(
                    phoneNum, startDate, endDate);

            // 获取通话时长分布
            List<Map<String, Object>> durationDistribution = callRecordDAO.getCallDurationDistribution(
                    phoneNum, startDate, endDate);

            // 获取每日通话趋势
            List<Map<String, Object>> dailyTrend = callRecordDAO.getDailyCallTrend(
                    phoneNum, startDate, endDate);

            // 构建返回结果
            result.put("analysisData", analysisData);
            result.put("typeDistribution", typeDistribution);
            result.put("durationDistribution", durationDistribution);
            result.put("dailyTrend", dailyTrend);

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("获取通话分析数据失败: " + e.getMessage());
        }

        return result;
    }
}

