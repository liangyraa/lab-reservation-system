package com.itheima.service;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.itheima.entity.ClassInfo;
import com.itheima.mapper.ClassInfoMapper;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Service
public class ClassInfoService extends ServiceImpl<ClassInfoMapper, ClassInfo> {

    public List<ClassInfo> getAllClasses() {
        return this.list();
    }

    public IPage<ClassInfo> getClassPage(Integer pageNum, Integer pageSize, String keyword) {
        Page<ClassInfo> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<ClassInfo> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.like(ClassInfo::getClassName, keyword);
        }
        wrapper.orderByAsc(ClassInfo::getClassName);
        return this.page(page, wrapper);
    }

    public int importClasses(MultipartFile file) throws Exception {
        InputStream inputStream = file.getInputStream();
        Workbook workbook = new XSSFWorkbook(inputStream);
        Sheet sheet = workbook.getSheetAt(0);
        
        List<ClassInfo> classList = new ArrayList<>();
        int rowCount = sheet.getPhysicalNumberOfRows();
        
        for (int i = 1; i < rowCount; i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;
            
            String className = getCellValue(row.getCell(0));
            if (className != null && !className.trim().isEmpty()) {
                ClassInfo classInfo = new ClassInfo();
                classInfo.setClassName(className.trim());
                classList.add(classInfo);
            }
        }
        
        workbook.close();
        inputStream.close();
        
        if (!classList.isEmpty()) {
            this.saveBatch(classList);
        }
        
        return classList.size();
    }

    private String getCellValue(org.apache.poi.ss.usermodel.Cell cell) {
        if (cell == null) return null;
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                return String.valueOf((long) cell.getNumericCellValue());
            default:
                return null;
        }
    }
}
