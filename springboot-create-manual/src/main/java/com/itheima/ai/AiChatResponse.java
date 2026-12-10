package com.itheima.ai;

import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 智能助手响应。
 *
 * <p>{@code usedLlm} 明确告知调用方本次回答是否经过大模型，
 * 便于前端提示"离线规则库结果"，也让接口行为可观测。</p>
 */
@Data
public class AiChatResponse {

    /** 回答正文（Markdown 友好，前端可直接渲染） */
    private String answer;

    /** 识别出的意图：BOOK / CHECK_AVAILABILITY / RULE_QA / UNKNOWN */
    private String intent;

    /** 本次回答是否使用了大模型 */
    private boolean usedLlm;

    /** 引用的知识来源，例如「规则：预约规则」「实验室：计算机实验室 B203」 */
    private List<String> sources = new ArrayList<>();

    /** 结构化动作，例如待确认的预约参数 */
    private Map<String, Object> action = new LinkedHashMap<>();
}
