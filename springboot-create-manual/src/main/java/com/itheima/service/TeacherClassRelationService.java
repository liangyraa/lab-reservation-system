package com.itheima.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.itheima.entity.TeacherClassRelation;
import com.itheima.mapper.TeacherClassRelationMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TeacherClassRelationService extends ServiceImpl<TeacherClassRelationMapper, TeacherClassRelation> {

    public List<TeacherClassRelation> getClassesByTeacherId(Long teacherId) {
        LambdaQueryWrapper<TeacherClassRelation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TeacherClassRelation::getTeacherId, teacherId);
        return this.list(wrapper);
    }

    public void saveOrUpdateTeacherClasses(Long teacherId, List<String> classNames) {
        LambdaQueryWrapper<TeacherClassRelation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TeacherClassRelation::getTeacherId, teacherId);
        this.remove(wrapper);

        for (String className : classNames) {
            if (className != null && !className.trim().isEmpty()) {
                TeacherClassRelation relation = new TeacherClassRelation();
                relation.setTeacherId(teacherId);
                relation.setClassName(className.trim());
                relation.setCreateTime(LocalDateTime.now());
                this.save(relation);
            }
        }
    }
}
