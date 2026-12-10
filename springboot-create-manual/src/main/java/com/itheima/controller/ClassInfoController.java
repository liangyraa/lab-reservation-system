package com.itheima.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.itheima.common.Result;
import com.itheima.entity.ClassInfo;
import com.itheima.service.ClassInfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/classes")
public class ClassInfoController {

    @Autowired
    private ClassInfoService classInfoService;

    @GetMapping
    public Result<List<ClassInfo>> getAllClasses() {
        return Result.success(classInfoService.getAllClasses());
    }

    @GetMapping("/page")
    public Result<IPage<ClassInfo>> getClassPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword) {
        return Result.success(classInfoService.getClassPage(pageNum, pageSize, keyword));
    }

    @PostMapping
    public Result<Void> addClass(@RequestBody ClassInfo classInfo) {
        classInfoService.save(classInfo);
        return Result.success();
    }

    @PutMapping
    public Result<Void> updateClass(@RequestBody ClassInfo classInfo) {
        classInfoService.updateById(classInfo);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteClass(@PathVariable Long id) {
        classInfoService.removeById(id);
        return Result.success();
    }

    @PostMapping("/import")
    public Result<Integer> importClasses(@RequestParam("file") MultipartFile file) {
        try {
            int count = classInfoService.importClasses(file);
            return Result.success(count);
        } catch (Exception e) {
            return Result.error("导入失败：" + e.getMessage());
        }
    }
}
