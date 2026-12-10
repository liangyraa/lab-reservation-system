package com.itheima.controller;

import com.itheima.common.Result;
import com.itheima.dto.LoginDTO;
import com.itheima.service.AuthService;
import com.itheima.vo.LoginVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody LoginDTO loginDTO) {
        LoginVO loginVO = authService.login(loginDTO.getUsername(), loginDTO.getPassword());
        if (loginVO == null) {
            return Result.error("用户名或密码错误");
        }
        return Result.success(loginVO);
    }
}
