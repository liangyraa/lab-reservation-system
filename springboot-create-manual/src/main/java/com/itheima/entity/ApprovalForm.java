
package com.itheima.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("approval_form")
public class ApprovalForm {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long reservationId;

    private String formNumber;

    private String qrCodePath;

    private String pdfPath;

    private Integer status;

    private LocalDateTime createTime;
}

