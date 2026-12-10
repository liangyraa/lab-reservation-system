package com.itheima.dto;

import lombok.Data;

import java.util.List;

@Data
public class UserImportDTO {
    private String username;
    private String password;
    private String name;
    private String role;
    private String phone;
    private String email;
}
