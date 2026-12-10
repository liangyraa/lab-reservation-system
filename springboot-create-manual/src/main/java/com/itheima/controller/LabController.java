package com.itheima.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itheima.common.Result;
import com.itheima.entity.Lab;
import com.itheima.service.LabService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/labs")
public class LabController {

    @Autowired
    private LabService labService;

    @GetMapping("/page")
    public Result<Page<Lab>> getLabPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword) {
        Page<Lab> page = labService.getLabPage(pageNum, pageSize, keyword);
        return Result.success(page);
    }

    @GetMapping
    public Result<List<Lab>> getAllLabs() {
        List<Lab> labs = labService.getAllLabs();
        return Result.success(labs);
    }

    @GetMapping("/reservation-status")
    public Result<List<Map<String, Object>>> getReservationStatus(@RequestParam String date) {
        return Result.success(labService.getReservationStatusByDate(date));
    }

    @GetMapping("/trend/last-7-days")
    public Result<List<Map<String, Object>>> getLast7DaysTrend() {
        return Result.success(labService.getLast7DaysTrend());
    }

    @GetMapping("/{id}")
    public Result<Lab> getLabById(@PathVariable Long id) {
        Lab lab = labService.getById(id);
        return Result.success(lab);
    }

    @GetMapping("/{id}/timeslots")
    public Result<Lab> getLabWithTimeSlots(@PathVariable Long id, @RequestParam(required = false) String date, HttpServletRequest request) {
        Object userIdObj = request.getAttribute("userId");
        Long currentUserId = userIdObj != null ? Long.valueOf(userIdObj.toString()) : null;
        String role = (String) request.getAttribute("role");
        Integer currentUserType = "TEACHER".equals(role) ? 2 : 1;
        Lab lab = labService.getLabWithTimeSlots(id, date, currentUserId, currentUserType);
        return Result.success(lab);
    }

    @PostMapping
    public Result<Void> addLab(@RequestBody Lab lab) {
        labService.save(lab);
        return Result.success();
    }

    @PutMapping
    public Result<Void> updateLab(@RequestBody Lab lab) {
        labService.updateById(lab);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteLab(@PathVariable Long id) {
        labService.removeById(id);
        return Result.success();
    }
}
