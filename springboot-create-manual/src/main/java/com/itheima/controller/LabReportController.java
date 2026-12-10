package com.itheima.controller;

import com.itheima.common.Result;
import com.itheima.entity.LabReport;
import com.itheima.service.LabReportService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/reports")
public class LabReportController {

    @Autowired
    private LabReportService reportService;

    @Autowired
    private com.itheima.service.ReportTaskService taskService;

    private final String uploadPath = "uploads/reports/";

    @PostMapping("/upload")
    public Result<Boolean> uploadReport(@RequestParam("files") MultipartFile[] files,
                                        @RequestParam("title") String title,
                                        @RequestParam("taskId") Long taskId,
                                        HttpServletRequest request) throws IOException {
        Long studentId = ((Number) request.getAttribute("userId")).longValue();
        String studentName = (String) request.getAttribute("username");

        com.itheima.entity.ReportTask task = taskService.getById(taskId);
        if (task == null) {
            return Result.error("任务不存在");
        }

        File uploadDir = new File(uploadPath);
        if (!uploadDir.exists()) {
            uploadDir.mkdirs();
        }

        List<String> filePaths = new ArrayList<>();
        for (MultipartFile file : files) {
            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            String newFilename = UUID.randomUUID().toString() + extension;
            String relativePath = uploadPath + newFilename;

            Path path = Paths.get(relativePath);
            Files.write(path, file.getBytes());
            
            filePaths.add(relativePath);
        }

        LabReport report = new LabReport();
        report.setStudentId(studentId);
        report.setStudentName(studentName);
        report.setTeacherId(task.getTeacherId());
        report.setTaskId(taskId);
        report.setTitle(title);
        report.setFilePath(String.join(",", filePaths));
        report.setSubmitTime(LocalDateTime.now());
        report.setStatus("PENDING");

        boolean success = reportService.submitReport(report);
        return Result.success(success);
    }

    @GetMapping("/my")
    public Result<List<LabReport>> getMyReports(HttpServletRequest request) {
        Long studentId = ((Number) request.getAttribute("userId")).longValue();
        return Result.success(reportService.findReportsByStudent(studentId));
    }

    @GetMapping("/task/{taskId}")
    public Result<List<LabReport>> getReportsByTask(@PathVariable Long taskId) {
        return Result.success(reportService.findReportsByTask(taskId));
    }

    @PostMapping("/review")
    public Result<Boolean> reviewReport(@RequestBody java.util.Map<String, Object> params) {
        Long id = Long.valueOf(params.get("id").toString());
        Integer score = Integer.valueOf(params.get("score").toString());
        String comment = params.get("comment") != null ? params.get("comment").toString() : "";
        boolean success = reportService.reviewReport(id, score, comment);
        return Result.success(success);
    }

    @GetMapping
    public Result<List<LabReport>> getAllReports(HttpServletRequest request) {
        Long userId = ((Number) request.getAttribute("userId")).longValue();
        return Result.success(reportService.findReportsByStudent(userId));
    }
}
