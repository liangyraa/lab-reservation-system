package com.itheima.ai;

import lombok.Data;

/**
 * 智能助手请求。
 */
@Data
public class AiChatRequest {

    /** 用户自然语言输入，例如「明天下午两点约 B203 两小时」 */
    private String message;

    /**
     * 是否确认执行。为 true 时，若解析出的时段可预约，会真正提交预约；
     * 默认 false，只返回可预约信息与确认动作，避免一句闲聊就建单。
     */
    private Boolean confirm;
}
