package com.itheima.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("teacher_class_relation")
public class TeacherClassRelation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long teacherId;

    private String className;

    private String semester;

    private String courseName;

    private LocalDateTime createTime;
}
