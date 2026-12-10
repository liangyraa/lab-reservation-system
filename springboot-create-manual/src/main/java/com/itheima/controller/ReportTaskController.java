package com.itheima.controller;

import com.itheima.common.Result;
import com.itheima.entity.ReportTask;
import com.itheima.entity.Student;
import com.itheima.entity.Teacher;
import com.itheima.service.ReportTaskService;
import com.itheima.service.StudentService;
import com.itheima.service.TeacherService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/report-tasks")
public class ReportTaskController {

    @Autowired
    private ReportTaskService taskService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private TeacherService teacherService;

    @PostMapping
    public Result<Boolean> createTask(@RequestBody ReportTask task, HttpServletRequest request) {
        Long teacherId = ((Number) request.getAttribute("userId")).longValue();

        Teacher teacher = teacherService.getById(teacherId);
        String teacherName = teacher != null ? teacher.getName() : (String) request.getAttribute("username");

        task.setTeacherId(teacherId);
        task.setTeacherName(teacherName);

        boolean success = taskService.createTask(task);
        return Result.success(success);
    }

    @GetMapping("/my")
    public Result<List<ReportTask>> getMyTasks(HttpServletRequest request) {
        Long teacherId = ((Number) request.getAttribute("userId")).longValue();
        return Result.success(taskService.findTasksByTeacher(teacherId));
    }

    @GetMapping("/{id}")
    public Result<ReportTask> getTaskById(@PathVariable Long id) {
        ReportTask task = taskService.getById(id);
        return Result.success(task);
    }

    @GetMapping("/class/{className}")
    public Result<List<ReportTask>> getTasksByClass(@PathVariable String className) {
        return Result.success(taskService.findTasksByClass(className));
    }

    @GetMapping("/{taskId}/unsubmitted")
    public Result<List<Student>> getUnsubmittedStudents(@PathVariable Long taskId) {
        ReportTask task = taskService.getById(taskId);
        if (task == null) {
            return Result.error("任务不存在");
        }

        List<Student> allStudents = studentService.findStudentsByClass(task.getClassName());
        List<Long> submittedStudentIds = taskService.findSubmittedStudentIds(taskId);

        List<Student> unsubmittedStudents = allStudents.stream()
                .filter(s -> !submittedStudentIds.contains(s.getId()))
                .collect(Collectors.toList());

        return Result.success(unsubmittedStudents);
    }

    @GetMapping("/{taskId}/deadline")
    public Result<Object> getTaskDeadline(@PathVariable Long taskId) {
        ReportTask task = taskService.getById(taskId);
        if (task == null) {
            return Result.error("任务不存在");
        }
        return Result.success(task.getDeadline());
    }

    @PutMapping("/{taskId}/deadline")
    public Result<Boolean> updateTaskDeadline(
            @PathVariable Long taskId,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime deadline) {
        boolean success = taskService.updateTaskDeadline(taskId, deadline);
        if (success) {
            return Result.success(true);
        } else {
            return Result.error("修改截止时间失败");
        }
    }

    @PutMapping("/{id}/status")
    public Result<Boolean> updateTaskStatus(@PathVariable Long id, @RequestParam Integer status) {
        return Result.success(taskService.updateTaskStatus(id, status));
    }
}
