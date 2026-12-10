package com.itheima.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.itheima.entity.LabReport;
import com.itheima.entity.ReportTask;
import com.itheima.mapper.LabReportMapper;
import com.itheima.mapper.ReportTaskMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReportTaskService extends ServiceImpl<ReportTaskMapper, ReportTask> {

    @Autowired
    private LabReportMapper labReportMapper;

    public boolean createTask(ReportTask task) {
        task.setStatus(0);
        task.setCreateTime(LocalDateTime.now());
        task.setUpdateTime(LocalDateTime.now());
        return this.save(task);
    }

    public List<ReportTask> findTasksByTeacher(Long teacherId) {
        LambdaQueryWrapper<ReportTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ReportTask::getTeacherId, teacherId)
                .orderByDesc(ReportTask::getCreateTime);
        return this.list(wrapper);
    }

    public List<ReportTask> findTasksByClass(String className) {
        LambdaQueryWrapper<ReportTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ReportTask::getClassName, className)
                .orderByDesc(ReportTask::getCreateTime);
        return this.list(wrapper);
    }

    public List<Long> findSubmittedStudentIds(Long taskId) {
        LambdaQueryWrapper<LabReport> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LabReport::getTaskId, taskId)
                .select(LabReport::getStudentId);
        List<LabReport> reports = labReportMapper.selectList(wrapper);
        return reports.stream()
                .map(LabReport::getStudentId)
                .collect(Collectors.toList());
    }

    public boolean updateTaskStatus(Long id, Integer status) {
        ReportTask task = this.getById(id);
        if (task == null) {
            return false;
        }
        task.setStatus(status);
        task.setUpdateTime(LocalDateTime.now());
        return this.updateById(task);
    }

    public boolean updateTaskDeadline(Long id, LocalDateTime deadline) {
        ReportTask task = this.getById(id);
        if (task == null) {
            return false;
        }
        task.setDeadline(deadline);
        task.setUpdateTime(LocalDateTime.now());
        return this.updateById(task);
    }
}
