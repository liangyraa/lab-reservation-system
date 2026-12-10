package com.itheima.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * OpenAI 兼容协议的轻量客户端（JDK 自带 HttpClient，不额外引依赖）。
 *
 * <p>任何异常（超时、限流、无 key）都返回 {@code Optional.empty()}，
 * 由上层降级到本地检索，保证接口永远有结果——这是把大模型当"增强"而非"依赖"的关键。</p>
 */
@Component
public class LlmClient {

    private static final Logger log = LoggerFactory.getLogger(LlmClient.class);

    private final AiProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public LlmClient(AiProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public boolean available() {
        return properties.isEnabled() && properties.llmConfigured();
    }

    /**
     * 发起一次对话补全。
     *
     * @param systemPrompt 系统提示词（约束回答边界，避免编造）
     * @param userPrompt   用户问题 + 检索到的上下文
     * @return 模型回答；未配置或调用失败时为空
     */
    public Optional<String> chat(String systemPrompt, String userPrompt) {
        if (!available()) {
            return Optional.empty();
        }
        String url = properties.getBaseUrl().replaceAll("/+$", "") + "/chat/completions";
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("model", properties.getModel());
            payload.put("temperature", 0.2);
            payload.put("messages", List.of(
                    Map.of("role", "system", "content", systemPrompt),
                    Map.of("role", "user", "content", userPrompt)));

            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(properties.getTimeoutSeconds()))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + properties.getApiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(
                            objectMapper.writeValueAsString(payload), StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() != 200) {
                log.warn("大模型返回非 200：{} {}", response.statusCode(),
                        abbreviate(response.body()));
                return Optional.empty();
            }

            JsonNode root = objectMapper.readTree(response.body());
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            return StringUtils.hasText(content) ? Optional.of(content.trim()) : Optional.empty();
        } catch (Exception e) {
            log.warn("大模型调用失败，降级为本地检索：{}", e.getMessage());
            return Optional.empty();
        }
    }

    private String abbreviate(String text) {
        if (text == null) {
            return "";
        }
        return text.length() <= 200 ? text : text.substring(0, 200) + "...";
    }
}
