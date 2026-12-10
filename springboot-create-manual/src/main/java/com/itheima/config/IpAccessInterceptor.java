package com.itheima.config;

import com.itheima.common.IpUtils;
import com.itheima.service.IpWhitelistService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class IpAccessInterceptor implements HandlerInterceptor {
    
    @Autowired
    private IpWhitelistService ipWhitelistService;
    
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String clientIp = IpUtils.getClientIp(request);
        
        if (!ipWhitelistService.isIpAllowed(clientIp)) {
            response.setStatus(403);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":403,\"message\":\"IP地址不在白名单中\"}");
            return false;
        }
        
        return true;
    }
}
