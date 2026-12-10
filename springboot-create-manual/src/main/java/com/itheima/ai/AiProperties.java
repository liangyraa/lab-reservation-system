package com.itheima.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * AI 模块配置。
 *
 * <p>设计要点：LLM 是<b>可选</b>能力。未配置 base-url / api-key / model 时，
 * 模块自动降级为「本地意图解析 + BM25 规则检索」，所有功能离线可用，
 * 因此答辩演示不依赖网络与付费额度。</p>
 *
 * <p>接入时只需设置三个环境变量（OpenAI 兼容协议，DeepSeek / 通义 / Kimi 均可）：</p>
 * <pre>
 * AI_BASE_URL=https://api.deepseek.com/v1
 * AI_API_KEY=sk-xxxx
 * AI_MODEL=deepseek-chat
 * </pre>
 */
@Component
@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    /** 总开关 */
    private boolean enabled = true;

    /** OpenAI 兼容接口地址，例如 https://api.deepseek.com/v1 */
    private String baseUrl = "";

    /** 接口密钥，缺失时降级为本地检索 */
    private String apiKey = "";

    /** 模型名，例如 deepseek-chat */
    private String model = "";

    /** 单次调用超时（秒） */
    private int timeoutSeconds = 20;

    /** 知识库检索返回的片段数 */
    private int topK = 3;

    public boolean llmConfigured() {
        return StringUtils.hasText(baseUrl) && StringUtils.hasText(apiKey) && StringUtils.hasText(model);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public int getTopK() {
        return topK;
    }

    public void setTopK(int topK) {
        this.topK = topK;
    }
}
