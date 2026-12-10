package com.itheima.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.itheima.entity.LabReport;
import com.itheima.entity.Student;
import com.itheima.mapper.LabReportMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class LabReportService extends ServiceImpl<LabReportMapper, LabReport> {

    @Autowired
    private StudentService studentService;

    public boolean submitReport(LabReport report) {
        report.setStatus("PENDING");
        report.setCreateTime(LocalDateTime.now());
        report.setUpdateTime(LocalDateTime.now());
        return this.save(report);
    }

    public List<LabReport> findReportsByStudent(Long studentId) {
        LambdaQueryWrapper<LabReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LabReport::getStudentId, studentId)
                .orderByDesc(LabReport::getSubmitTime);
        return this.list(wrapper);
    }

    public List<LabReport> findReportsByTask(Long taskId) {
        LambdaQueryWrapper<LabReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LabReport::getTaskId, taskId)
                .orderByDesc(LabReport::getSubmitTime);
        List<LabReport> reports = this.list(wrapper);
        fillStudentInfo(reports);
        return reports;
    }

    public List<LabReport> findReportsByTeacher(Long teacherId) {
        LambdaQueryWrapper<LabReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LabReport::getTeacherId, teacherId)
                .orderByDesc(LabReport::getSubmitTime);
        List<LabReport> reports = this.list(wrapper);
        fillStudentInfo(reports);
        return reports;
    }

    private void fillStudentInfo(List<LabReport> reports) {
        for (LabReport report : reports) {
            Student student = studentService.getById(report.getStudentId());
            if (student != null) {
                report.setStudentUsername(student.getUsername());
                report.setStudentName(student.getName());
                report.setStudentClass(student.getClassName());
            }
        }
    }

    public List<LabReport> findPendingReports() {
        LambdaQueryWrapper<LabReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LabReport::getStatus, "PENDING")
                .orderByDesc(LabReport::getSubmitTime);
        return this.list(wrapper);
    }

    public boolean reviewReport(Long reportId, Integer score, String comment) {
        LabReport report = this.getById(reportId);
        if (report == null || "REVIEWED".equals(report.getStatus())) {
            return false;
        }

        report.setStatus("REVIEWED");
        report.setScore(score);
        report.setComment(comment);
        report.setReviewTime(LocalDateTime.now());
        report.setUpdateTime(LocalDateTime.now());

        return this.updateById(report);
    }
}

