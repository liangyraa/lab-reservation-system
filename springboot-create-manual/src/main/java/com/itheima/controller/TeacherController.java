package com.itheima.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itheima.common.Result;
import com.itheima.entity.Teacher;
import com.itheima.entity.TeacherClassRelation;
import com.itheima.service.TeacherClassRelationService;
import com.itheima.service.TeacherService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/teachers")
public class TeacherController {

    @Autowired
    private TeacherService teacherService;

    @Autowired
    private TeacherClassRelationService teacherClassRelationService;

    @GetMapping("/page")
    public Result<Page<Teacher>> getTeacherPage(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        try {
            Page<Teacher> page = teacherService.getTeacherPage(keyword, pageNum, pageSize);
            return Result.success(page);
        } catch (Exception e) {
            return Result.error("查询失败：" + e.getMessage());
        }
    }

    @PostMapping
    public Result<Teacher> save(@RequestBody Teacher teacher) {
        try {
            boolean success = teacherService.saveTeacher(teacher);
            if (success) {
                return Result.success(teacher);
            }
            return Result.error("保存失败");
        } catch (Exception e) {
            return Result.error("保存失败：" + e.getMessage());
        }
    }

    @PutMapping
    public Result<Boolean> update(@RequestBody Teacher teacher) {
        try {
            boolean success = teacherService.updateById(teacher);
            return Result.success(success);
        } catch (Exception e) {
            return Result.error("更新失败：" + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        try {
            boolean success = teacherService.removeById(id);
            return Result.success(success);
        } catch (Exception e) {
            return Result.error("删除失败：" + e.getMessage());
        }
    }

    @PostMapping("/import")
    public Result<Integer> importExcel(@RequestParam("file") MultipartFile file) {
        try {
            int count = teacherService.importTeachersFromExcel(file);
            return Result.success(count);
        } catch (Exception e) {
            return Result.error("导入失败：" + e.getMessage());
        }
    }

    @GetMapping("/relations/{teacherId}")
    public Result<List<TeacherClassRelation>> getTeacherRelations(@PathVariable Long teacherId) {
        return Result.success(teacherClassRelationService.getClassesByTeacherId(teacherId));
    }

    @PostMapping("/relations")
    public Result<Boolean> saveTeacherRelations(@RequestBody Map<String, Object> params) {
        try {
            Long teacherId = Long.valueOf(params.get("teacherId").toString());
            String className = params.get("className") != null ? params.get("className").toString() : null;
            String courseName = params.get("courseName") != null ? params.get("courseName").toString() : null;

            LambdaQueryWrapper<TeacherClassRelation> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(TeacherClassRelation::getTeacherId, teacherId);
            teacherClassRelationService.remove(wrapper);

            if (className != null && !className.trim().isEmpty()) {
                TeacherClassRelation relation = new TeacherClassRelation();
                relation.setTeacherId(teacherId);
                relation.setClassName(className.trim());
                relation.setCourseName(courseName != null ? courseName.trim() : null);
                relation.setCreateTime(LocalDateTime.now());
                teacherClassRelationService.save(relation);
            }
            return Result.success(true);
        } catch (Exception e) {
            return Result.error("保存失败：" + e.getMessage());
        }
    }

    @RequestMapping(value = "/me", method = RequestMethod.GET)
    public Result<Teacher> getMyInfo(jakarta.servlet.http.HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        Teacher teacher = teacherService.findByUsername(username);
        if (teacher != null) {
            teacher.setPassword(null);
        }
        return Result.success(teacher);
    }

    @RequestMapping(value = "/me", method = RequestMethod.PUT)
    public Result<Boolean> updateMyInfo(@RequestBody java.util.Map<String, String> params, jakarta.servlet.http.HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        Teacher dbTeacher = teacherService.findByUsername(username);
        if (dbTeacher == null) {
            return Result.error("用户不存在");
        }

        dbTeacher.setName(params.get("name"));
        dbTeacher.setPhone(params.get("phone"));
        dbTeacher.setEmail(params.get("email"));

        String oldPwd = params.get("oldPassword");
        String newPwd = params.get("newPassword");

        if (oldPwd != null && !oldPwd.isEmpty() && newPwd != null && !newPwd.isEmpty()) {
            if (!dbTeacher.getPassword().equals(oldPwd)) {
                return Result.error("原密码错误");
            }
            dbTeacher.setPassword(newPwd);
        }

        return Result.success(teacherService.updateById(dbTeacher));
    }
}

