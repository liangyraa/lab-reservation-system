package com.itheima.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itheima.common.Result;
import com.itheima.entity.Admin;
import com.itheima.service.AdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admins")
public class AdminController {

    @Autowired
    private AdminService adminService;

    @GetMapping("/page")
    public Result<Page<Admin>> getAdminPage(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        try {
            Page<Admin> page = adminService.getAdminPage(keyword, pageNum, pageSize);
            return Result.success(page);
        } catch (Exception e) {
            return Result.error("查询失败：" + e.getMessage());
        }
    }

    @PostMapping
    public Result<Boolean> save(@RequestBody Admin admin) {
        try {
            boolean success = adminService.saveAdmin(admin);
            return Result.success(success);
        } catch (Exception e) {
            return Result.error("保存失败：" + e.getMessage());
        }
    }

    @PutMapping
    public Result<Boolean> update(@RequestBody Admin admin) {
        try {
            boolean success = adminService.updateById(admin);
            return Result.success(success);
        } catch (Exception e) {
            return Result.error("更新失败：" + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        try {
            boolean success = adminService.removeById(id);
            return Result.success(success);
        } catch (Exception e) {
            return Result.error("删除失败：" + e.getMessage());
        }
    }

    @RequestMapping(value = "/me", method = RequestMethod.GET)
    public Result<Admin> getMyInfo(jakarta.servlet.http.HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        Admin admin = adminService.findByUsername(username);
        if (admin != null) {
            admin.setPassword(null);
        }
        return Result.success(admin);
    }

    @RequestMapping(value = "/me", method = RequestMethod.PUT)
    public Result<Boolean> updateMyInfo(@RequestBody java.util.Map<String, String> params, jakarta.servlet.http.HttpServletRequest request) {
        String username = (String) request.getAttribute("username");
        Admin dbAdmin = adminService.findByUsername(username);
        if (dbAdmin == null) {
            return Result.error("用户不存在");
        }

        dbAdmin.setName(params.get("name"));
        dbAdmin.setPhone(params.get("phone"));
        dbAdmin.setEmail(params.get("email"));

        String oldPwd = params.get("oldPassword");
        String newPwd = params.get("newPassword");

        if (oldPwd != null && !oldPwd.isEmpty() && newPwd != null && !newPwd.isEmpty()) {
            if (!dbAdmin.getPassword().equals(oldPwd)) {
                return Result.error("原密码错误");
            }
            dbAdmin.setPassword(newPwd);
        }

        return Result.success(adminService.updateById(dbAdmin));
    }
}
