package com.itheima.service;

import com.itheima.common.JwtUtils;
import com.itheima.entity.Admin;
import com.itheima.entity.Student;
import com.itheima.entity.Teacher;
import com.itheima.vo.LoginVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    @Autowired
    private StudentService studentService;

    @Autowired
    private TeacherService teacherService;

    @Autowired
    private AdminService adminService;

    @Autowired
    private JwtUtils jwtUtils;

    public LoginVO login(String username, String password) {
        Student student = studentService.findByUsername(username);
        if (student != null && student.getPassword().equals(password)) {
            if (student.getStatus() != 1) {
                return null;
            }
            String token = jwtUtils.generateToken(student.getId(), student.getUsername(), "STUDENT");
            LoginVO loginVO = new LoginVO();
            loginVO.setUserId(student.getId());
            loginVO.setUsername(student.getUsername());
            loginVO.setName(student.getName());
            loginVO.setRole("STUDENT");
            loginVO.setToken(token);
            loginVO.setClassName(student.getClassName());
            loginVO.setPhone(student.getPhone());
            loginVO.setEmail(student.getEmail());
            return loginVO;
        }

        Teacher teacher = teacherService.findByUsername(username);
        if (teacher != null && teacher.getPassword().equals(password)) {
            if (teacher.getStatus() != 1) {
                return null;
            }
            String token = jwtUtils.generateToken(teacher.getId(), teacher.getUsername(), "TEACHER");
            LoginVO loginVO = new LoginVO();
            loginVO.setUserId(teacher.getId());
            loginVO.setUsername(teacher.getUsername());
            loginVO.setName(teacher.getName());
            loginVO.setRole("TEACHER");
            loginVO.setToken(token);
            return loginVO;
        }

        Admin admin = adminService.findByUsername(username);
        if (admin != null && admin.getPassword().equals(password)) {
            if (admin.getStatus() != 1) {
                return null;
            }
            String adminRole = admin.getRole() != null ? admin.getRole() : "ADMIN";
            String token = jwtUtils.generateToken(admin.getId(), admin.getUsername(), adminRole);
            LoginVO loginVO = new LoginVO();
            loginVO.setUserId(admin.getId());
            loginVO.setUsername(admin.getUsername());
            loginVO.setName(admin.getName());
            loginVO.setRole(adminRole);
            loginVO.setToken(token);
            return loginVO;
        }

        return null;
    }
}
