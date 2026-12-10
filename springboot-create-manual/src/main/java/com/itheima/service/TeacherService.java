package com.itheima.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.itheima.entity.Teacher;
import com.itheima.entity.TeacherClassRelation;
import com.itheima.mapper.TeacherMapper;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDateTime;

@Service
public class TeacherService extends ServiceImpl<TeacherMapper, Teacher> {

    @Autowired
    private TeacherClassRelationService teacherClassRelationService;

    public Page<Teacher> getTeacherPage(String keyword, int pageNum, int pageSize) {
        Page<Teacher> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Teacher> wrapper = new LambdaQueryWrapper<>();

        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(Teacher::getName, keyword)
                    .or().like(Teacher::getUsername, keyword)
                    .or().like(Teacher::getPhone, keyword));
        }

        wrapper.orderByDesc(Teacher::getCreateTime);

        return this.page(page, wrapper);
    }

    public boolean saveTeacher(Teacher teacher) {
        if (teacher.getStatus() == null) {
            teacher.setStatus(1);
        }
        if (teacher.getPassword() == null || teacher.getPassword().isEmpty()) {
            teacher.setPassword("123456");
        }
        return this.save(teacher);
    }

    public int importTeachersFromExcel(MultipartFile file) throws Exception {
        InputStream inputStream = file.getInputStream();
        Workbook workbook = new XSSFWorkbook(inputStream);
        Sheet sheet = workbook.getSheetAt(0);

        int successCount = 0;
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            try {
                String username = getCellValue(row.getCell(0));
                String name = getCellValue(row.getCell(1));
                String phone = getCellValue(row.getCell(2));
                String email = getCellValue(row.getCell(3));
                String className = getCellValue(row.getCell(4));
                String courseName = getCellValue(row.getCell(5));

                LambdaQueryWrapper<Teacher> wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(Teacher::getUsername, username);
                if (this.count(wrapper) > 0) continue;

                Teacher teacher = new Teacher();
                teacher.setUsername(username);
                teacher.setPassword("123456");
                teacher.setName(name);
                teacher.setPhone(phone);
                teacher.setEmail(email);
                teacher.setStatus(1);

                if (this.save(teacher)) {
                    successCount++;

                    if (className != null && !className.trim().isEmpty()) {
                        TeacherClassRelation relation = new TeacherClassRelation();
                        relation.setTeacherId(teacher.getId());
                        relation.setClassName(className.trim());
                        relation.setCourseName(courseName != null && !courseName.trim().isEmpty() ? courseName.trim() : null);
                        relation.setCreateTime(LocalDateTime.now());
                        teacherClassRelationService.save(relation);
                    }
                }
            } catch (Exception e) {
                continue;
            }
        }

        workbook.close();
        inputStream.close();
        return successCount;
    }

    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        cell.setCellType(CellType.STRING);
        return cell.getStringCellValue().trim();
    }

    public Teacher findByUsername(String username) {
        LambdaQueryWrapper<Teacher> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Teacher::getUsername, username);
        return this.getOne(wrapper);
    }
}
