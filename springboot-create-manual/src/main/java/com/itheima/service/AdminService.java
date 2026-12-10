package com.itheima.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.itheima.entity.Admin;
import com.itheima.mapper.AdminMapper;
import org.springframework.stereotype.Service;

@Service
public class AdminService extends ServiceImpl<AdminMapper, Admin> {

    public Page<Admin> getAdminPage(String keyword, int pageNum, int pageSize) {
        Page<Admin> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Admin> wrapper = new LambdaQueryWrapper<>();

        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(Admin::getName, keyword)
                    .or().like(Admin::getUsername, keyword)
                    .or().like(Admin::getPhone, keyword));
        }

        wrapper.orderByDesc(Admin::getCreateTime);

        return this.page(page, wrapper);
    }

    public boolean saveAdmin(Admin admin) {
        if (admin.getStatus() == null) {
            admin.setStatus(1);
        }
        return this.save(admin);
    }

    public Admin findByUsername(String username) {
        LambdaQueryWrapper<Admin> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Admin::getUsername, username);
        return this.getOne(wrapper);
    }
}

