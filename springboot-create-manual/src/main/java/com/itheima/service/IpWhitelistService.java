package com.itheima.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.itheima.common.IpUtils;
import com.itheima.entity.IpWhitelist;
import com.itheima.mapper.IpWhitelistMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class IpWhitelistService extends ServiceImpl<IpWhitelistMapper, IpWhitelist> {

    public boolean isIpAllowed(String ip) {
        List<IpWhitelist> whitelist = list(new LambdaQueryWrapper<IpWhitelist>()
                .eq(IpWhitelist::getStatus, 1));

        if (whitelist.isEmpty()) {
            return true;
        }

        for (IpWhitelist item : whitelist) {
            if (item.getIpRange().contains("-")) {
                if (isIpInRange(ip, item.getIpRange())) {
                    return true;
                }
            } else if (item.getIpRange().contains("/")) {
                if (IpUtils.isIpInRange(ip, item.getIpRange())) {
                    return true;
                }
            } else {
                if (ip.equals(item.getIpRange())) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isIpInRange(String ip, String range) {
        String[] parts = range.split("-");
        long ipLong = IpUtils.ipToLong(ip);
        long startLong = IpUtils.ipToLong(parts[0]);
        long endLong = IpUtils.ipToLong(parts[1]);
        return ipLong >= startLong && ipLong <= endLong;
    }
}
