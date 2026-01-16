package com.service.impl;

import com.dao.SmsRecordDAO;
import com.model.SmsAnalysisByPhoneTime;
import com.model.SmsRecordDetail;
import com.service.SmsRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 短信记录 Service 实现类
 */
@Service("smsRecordService")
public class SmsRecordServiceImpl implements SmsRecordService {

    @Autowired
    private SmsRecordDAO smsRecordDAO;

    @Override
    public Map<String, Object> querySmsRecords(String phoneNum, String smsType,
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
            List<SmsRecordDetail> records = smsRecordDAO.querySmsRecords(
                    phoneNum, smsType, startDate, endDate, status, offset, pageSize);

            // 查询总数
            int total = smsRecordDAO.countSmsRecords(
                    phoneNum, smsType, startDate, endDate, status);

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
            throw new RuntimeException("查询短信记录失败: " + e.getMessage());
        }

        return result;
    }

    @Override
    public Map<String, Object> getSmsAnalysis(String phoneNum, Date startDate,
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

            // 获取短信分析数据
            List<SmsAnalysisByPhoneTime> analysisData = smsRecordDAO.getSmsAnalysis(
                    phoneNum, startDate, endDate, timeDimension);

            // 获取短信类型分布
            List<Map<String, Object>> typeDistribution = smsRecordDAO.getSmsTypeDistribution(
                    phoneNum, startDate, endDate);

            // 获取短信长度分布
            List<Map<String, Object>> lengthDistribution = smsRecordDAO.getSmsLengthDistribution(
                    phoneNum, startDate, endDate);

            // 获取每日短信趋势
            List<Map<String, Object>> dailyTrend = smsRecordDAO.getDailySmsTrend(
                    phoneNum, startDate, endDate);

            // 获取短信发送接收比例
            List<Map<String, Object>> sendReceiveRatio = smsRecordDAO.getSmsSendReceiveRatio(
                    phoneNum, startDate, endDate);

            // 构建返回结果
            result.put("analysisData", analysisData);
            result.put("typeDistribution", typeDistribution);
            result.put("lengthDistribution", lengthDistribution);
            result.put("dailyTrend", dailyTrend);
            result.put("sendReceiveRatio", sendReceiveRatio);

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("获取短信分析数据失败: " + e.getMessage());
        }

        return result;
    }
}

