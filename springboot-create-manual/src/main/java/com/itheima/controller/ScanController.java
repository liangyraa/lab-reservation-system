package com.itheima.controller;

import com.itheima.common.Result;
import com.itheima.entity.LabReservation;
import com.itheima.service.LabReservationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/scan")
public class ScanController {

    @Autowired
    private LabReservationService reservationService;

    @PostMapping("/verify")
    public Result<Map<String, Object>> verifyQRCode(
            @RequestBody Map<String, String> params,
            HttpServletRequest request) {
        
        String qrContent = params.get("qrContent");
        if (qrContent == null || qrContent.isEmpty()) {
            return Result.error("二维码内容不能为空");
        }

        try {
            String role = (String) request.getAttribute("role");
            if (!"SCAN_ADMIN".equals(role)) {
                return Result.error("无权进行扫码验证");
            }

            Long reservationId = extractReservationId(qrContent);
            
            if (reservationId == null) {
                return Result.error("二维码格式错误");
            }

            LabReservation reservation = reservationService.getById(reservationId);
            
            if (reservation == null) {
                return Result.error("预约记录不存在");
            }

            Map<String, Object> result = new HashMap<>();
            
            if ("APPROVED".equals(reservation.getStatus())) {
                LocalDate today = LocalDate.now();
                LocalTime now = LocalTime.now();
                
                boolean isToday = reservation.getReservationDate().equals(today);
                LocalTime startTime = reservation.getStartTime().toLocalTime();
                LocalTime endTime = reservation.getEndTime().toLocalTime();
                LocalTime earliestScanTime = startTime.minusHours(1);
                
                boolean isInTimeRange = !now.isBefore(earliestScanTime) && !now.isAfter(endTime);
                
                if (isToday && isInTimeRange) {
                    result.put("valid", true);
                    result.put("message", "验证通过");
                    result.put("userName", reservation.getUserName());
                    result.put("labName", reservation.getLabName());
                    result.put("purpose", reservation.getPurpose());
                    result.put("timeRange", startTime + " - " + endTime);
                    
                    return Result.success(result);
                } else {
                    result.put("valid", false);
                    if (!isToday) {
                        result.put("message", "不在预约日期内");
                    } else if (now.isBefore(earliestScanTime)) {
                        result.put("message", "还未到扫码时间（可提前1小时扫码）");
                    } else {
                        result.put("message", "不在预约时间段内");
                    }
                    result.put("userName", reservation.getUserName());
                    result.put("labName", reservation.getLabName());
                    
                    return Result.success(result);
                }
            }

            result.put("valid", false);
            result.put("message", "预约未通过审批");
            result.put("status", reservation.getStatus());
            result.put("userName", reservation.getUserName());
            
            return Result.success(result);
            
        } catch (Exception e) {
            return Result.error("验证失败：" + e.getMessage());
        }
    }

    private Long extractReservationId(String qrContent) {
        try {
            if (qrContent.contains("预约编号:")) {
                String[] parts = qrContent.split("\\|");
                for (String part : parts) {
                    if (part.startsWith("预约编号:")) {
                        String idStr = part.substring("预约编号:".length());
                        return Long.parseLong(idStr);
                    }
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }
}
