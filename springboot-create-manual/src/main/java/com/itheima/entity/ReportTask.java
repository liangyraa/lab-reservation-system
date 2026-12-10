package com.itheima.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("report_task")
public class ReportTask {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long teacherId;

    private String teacherName;

    private String className;

    private String title;

    private String description;

    private LocalDateTime deadline;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
