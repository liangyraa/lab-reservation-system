
package com.itheima.config;

import com.itheima.common.JwtUtils;
import com.itheima.common.Result;
import com.itheima.common.RoleConstants;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Slf4j
@Component
public class JwtInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtUtils jwtUtils;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String token = request.getHeader("Authorization");

        if (!StringUtils.hasText(token) || !token.startsWith("Bearer ")) {
            token = request.getParameter("token");
        }

        if (!StringUtils.hasText(token)) {
            sendError(response, "未登录或令牌无效");
            return false;
        }

        if (token.startsWith("Bearer ")) {
            token = token.substring(7);
        }

        try {
            if (jwtUtils.isTokenExpired(token)) {
                sendError(response, "令牌已过期");
                return false;
            }

            Claims claims = jwtUtils.parseToken(token);
            request.setAttribute("userId", claims.get("userId"));
            request.setAttribute("username", claims.getSubject());
            request.setAttribute("role", claims.get("role"));

            return true;
        } catch (Exception e) {
            sendError(response, "令牌解析失败");
            return false;
        }
    }

    private void sendError(HttpServletResponse response, String message) throws Exception {
        response.setContentType("application/json;charset=UTF-8");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.getWriter().write(Result.error(message).toString());
    }
}
