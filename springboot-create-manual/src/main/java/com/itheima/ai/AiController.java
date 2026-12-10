package com.itheima.ai;

import com.itheima.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 实验室智能助手接口。
 *
 * <p>鉴权沿用全局 JwtInterceptor（/api/** 拦截），
 * 角色从拦截器写入的 request attribute 中取，与其它控制器保持一致。</p>
 */
@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiAssistantService assistantService;

    public AiController(AiAssistantService assistantService) {
        this.assistantService = assistantService;
    }

    /**
     * 对话入口。
     *
     * <pre>
     * POST /api/ai/chat
     * { "message": "明天下午两点约B203两小时" }
     * { "message": "明天下午两点约B203两小时", "confirm": true }
     * </pre>
     */
    @PostMapping("/chat")
    public Result<AiChatResponse> chat(@RequestBody AiChatRequest request, HttpServletRequest httpRequest) {
        Object userIdAttr = httpRequest.getAttribute("userId");
        if (!(userIdAttr instanceof Number number)) {
            return Result.error("用户未登录");
        }
        Long userId = number.longValue();
        String userName = (String) httpRequest.getAttribute("username");
        String role = (String) httpRequest.getAttribute("role");
        Integer userType = "TEACHER".equals(role) ? 2 : ("STUDENT".equals(role) ? 1 : 0);

        return Result.success(assistantService.chat(request, userId, userName, userType));
    }

    /** 健康检查：是否接入了大模型、知识库片段数 */
    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        return Result.success(assistantService.health());
    }
}
