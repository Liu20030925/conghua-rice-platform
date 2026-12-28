package com.conghua.rice.client;

import com.conghua.rice.common.BusinessException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class LlmClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${llm.base-url}")
    private String baseUrl;

    @Value("${llm.api-key}")
    private String apiKey;

    @Value("${llm.chat-model}")
    private String chatModel;

    public String chat(String systemPrompt, String userPrompt) {
        Map<String, Object> body = Map.of(
                "model", chatModel,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)),
                "temperature", 0.7);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        try {
            ResponseEntity<String> resp = restTemplate.postForEntity(
                    baseUrl + "/chat/completions",
                    new HttpEntity<>(body, headers),
                    String.class);
            JsonNode root = objectMapper.readTree(resp.getBody());
            JsonNode choices = root.path("choices");
            // HTTP 200 也可能是错误 JSON（额度耗尽 / Key 失效），不能静默返回空串
            if (!choices.isArray() || choices.isEmpty()) {
                log.error("大模型返回异常响应：{}", brief(resp.getBody()));
                throw new BusinessException(503, "大模型服务返回异常，请稍后重试");
            }
            String content = choices.path(0).path("message").path("content").asText("");
            if (content.isBlank()) {
                log.error("大模型返回空内容：{}", brief(resp.getBody()));
                throw new BusinessException(503, "大模型未返回有效内容，请稍后重试");
            }
            return content;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用大模型失败：{}", e.getMessage());
            throw new BusinessException(500, "大模型服务调用失败，请检查 API Key 配置");
        }
    }

    private String brief(String text) {
        if (text == null) {
            return "";
        }
        return text.length() > 300 ? text.substring(0, 300) + "..." : text;
    }
}
