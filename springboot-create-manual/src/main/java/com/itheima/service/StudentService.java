package com.itheima.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.itheima.entity.Student;
import com.itheima.mapper.StudentMapper;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;

@Service
public class  StudentService extends ServiceImpl<StudentMapper, Student> {

    public Page<Student> getStudentPage(String keyword, String className, int pageNum, int pageSize) {
        Page<Student> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<>();

        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(Student::getName, keyword)
                    .or().like(Student::getUsername, keyword)
                    .or().like(Student::getPhone, keyword));
        }

        if (className != null && !className.isEmpty()) {
            wrapper.like(Student::getClassName, className);
        }

        wrapper.orderByDesc(Student::getCreateTime);

        return this.page(page, wrapper);
    }

    public boolean saveStudent(Student student) {
        if (student.getStatus() == null) {
            student.setStatus(1);
        }
        if (student.getPassword() == null || student.getPassword().isEmpty()) {
            student.setPassword("123456");
        }
        return this.save(student);
    }

    public int importStudentsFromExcel(MultipartFile file) throws Exception {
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

                LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(Student::getUsername, username);
                if (this.count(wrapper) > 0) continue;

                Student student = new Student();
                student.setUsername(username);
                student.setPassword("123456");
                student.setName(name);
                student.setPhone(phone);
                student.setEmail(email);
                student.setClassName(className);
                student.setStatus(1);

                if (this.save(student)) {
                    successCount++;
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

    public Student findByUsername(String username) {
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Student::getUsername, username);
        return this.getOne(wrapper);
    }

    public List<Student> findStudentsByClass(String className) {
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Student::getClassName, className)
                .eq(Student::getStatus, 1)
                .orderByAsc(Student::getUsername);
        return this.list(wrapper);
    }
}
