package com.itheima.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@TableName("lab")
public class Lab {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String labName;

    private String location;

    private Integer capacity;

    private String equipment;

    private String openTime;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableField(exist = false)
    private String useStatus;

    @TableField(exist = false)
    private List<Map<String, Object>> timeSlots;
}
