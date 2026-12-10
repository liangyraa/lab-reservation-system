package com.itheima.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itheima.common.Result;
import com.itheima.entity.Student;
import com.itheima.service.StudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    @Autowired
    private StudentService studentService;

    @GetMapping("/page")
    public Result<Page<Student>> getStudentPage(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String className,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        try {
            Page<Student> page = studentService.getStudentPage(keyword, className, pageNum, pageSize);
            return Result.success(page);
        } catch (Exception e) {
            return Result.error("查询失败：" + e.getMessage());
        }
    }

    @PostMapping
    public Result<Boolean> save(@RequestBody Student student) {
        try {
            boolean success = studentService.saveStudent(student);
            return Result.success(success);
        } catch (Exception e) {
            return Result.error("保存失败：" + e.getMessage());
        }
    }

    @PutMapping
    public Result<Boolean> update(@RequestBody Student student) {
        try {
            boolean success = studentService.updateById(student);
            return Result.success(success);
        } catch (Exception e) {
            return Result.error("更新失败：" + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        try {
            boolean success = studentService.removeById(id);
            return Result.success(success);
        } catch (Exception e) {
            return Result.error("删除失败：" + e.getMessage());
        }
    }

    @PostMapping("/import")
    public Result<Integer> importExcel(@RequestParam("file") MultipartFile file) {
        try {
            int count = studentService.importStudentsFromExcel(file);
            return Result.success(count);
        } catch (Exception e) {
            return Result.error("导入失败：" + e.getMessage());
        }
    }

    @RequestMapping(value = "/me", method = RequestMethod.GET)
    public Result<Student> getMyInfo(jakarta.servlet.http.HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        System.out.println(">>> 当前请求的用户名: " + username); 
        
        if (username == null || username.isEmpty()) {
            return Result.error("未获取到用户信息，请重新登录");
        }

        Student student = studentService.findByUsername(username);
        if (student == null) {
            return Result.error("未找到该用户信息");
        }
        student.setPassword(null);
        return Result.success(student);
    }

    @RequestMapping(value = "/me", method = RequestMethod.PUT)
    public Result<Boolean> updateMyInfo(@RequestBody java.util.Map<String, String> params, jakarta.servlet.http.HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        Student dbStudent = studentService.findByUsername(username);
        if (dbStudent == null) {
            return Result.error("用户不存在");
        }

        dbStudent.setName(params.get("name"));
        dbStudent.setPhone(params.get("phone"));
        dbStudent.setEmail(params.get("email"));
        dbStudent.setClassName(params.get("className"));

        String oldPwd = params.get("oldPassword");
        String newPwd = params.get("newPassword");

        if (oldPwd != null && !oldPwd.isEmpty() && newPwd != null && !newPwd.isEmpty()) {
            if (!dbStudent.getPassword().equals(oldPwd)) {
                return Result.error("原密码错误");
            }
            dbStudent.setPassword(newPwd);
        }

        return Result.success(studentService.updateById(dbStudent));
    }
}

