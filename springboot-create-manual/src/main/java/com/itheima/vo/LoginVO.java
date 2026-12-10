package com.itheima.vo;

import lombok.Data;

@Data
public class LoginVO {
    private Long userId;
    private String username;
    private String name;
    private String role;
    private String token;
    private String className;
    private String phone;
    private String email;
}
