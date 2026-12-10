package com.itheima.entity;

import lombok.Data;

@Data
public class IpWhitelist {
    private Long id;
    private String ipRange;
    private String description;
    private Integer status;
}
