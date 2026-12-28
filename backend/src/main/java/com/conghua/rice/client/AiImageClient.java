package com.conghua.rice.client;

import com.conghua.rice.common.BusinessException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * 阿里云 DashScope 万相（wanx）文生图客户端。
 * 异步接口：提交任务 → 轮询 task 状态（约 6~20 秒出图）→ 返回临时图片 URL（24 小时有效），
 * 调用方需立即下载转存到本地 uploads 目录。
 * 计费说明：wanx2.1-t2i-turbo 约 0.14 元/张，与 chat 模型分属不同计费项。
 */
@Slf4j
@Component
public class AiImageClient {

    private static final String SUBMIT_URL =
            "https://dashscope.aliyuncs.com/api/v1/services/aigc/text2image/image-synthesis";
    private static final String TASK_URL = "https://dashscope.aliyuncs.com/api/v1/tasks/";
    /** 轮询次数上限：8 次 × 5 秒 ≈ 40 秒，超过视为失败（实际通常 6~20 秒） */
    private static final int MAX_POLL = 8;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${llm.api-key}")
    private String apiKey;

    @Value("${llm.image-model:wanx2.1-t2i-turbo}")
    private String imageModel;

    public AiImageClient(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    /** 生成一张图片，返回临时 URL。size 如 "1024*576"（16:9，适配文章封面）。 */
    public String generate(String prompt, String size) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);
        headers.set("X-DashScope-Async", "enable");

        Map<String, Object> body = Map.of(
                "model", imageModel,
                "input", Map.of("prompt", prompt),
                "parameters", Map.of("size", size, "n", 1, "prompt_extend", true));

        String taskId;
        try {
            ResponseEntity<String> resp = restTemplate.postForEntity(
                    SUBMIT_URL, new HttpEntity<>(body, headers), String.class);
            JsonNode root = objectMapper.readTree(resp.getBody());
            taskId = root.path("output").path("task_id").asText("");
            String status = root.path("output").path("task_status").asText("");
            if (taskId.isBlank() || "FAILED".equals(status)) {
                log.error("文生图任务提交失败：{}", brief(resp.getBody()));
                throw new BusinessException(503, "AI 生图任务提交失败，请稍后重试");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("文生图提交异常：{}", e.getMessage());
            throw new BusinessException(503, "AI 生图服务连接失败，请稍后重试");
        }

        // 轮询任务状态
        for (int i = 0; i < MAX_POLL; i++) {
            try {
                Thread.sleep(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new BusinessException(500, "生成被中断");
            }
            try {
                ResponseEntity<String> resp = restTemplate.getForEntity(
                        TASK_URL + taskId, String.class);
                JsonNode out = objectMapper.readTree(resp.getBody()).path("output");
                String status = out.path("task_status").asText("");
                if ("SUCCEEDED".equals(status)) {
                    String url = out.path("results").path(0).path("url").asText("");
                    if (url.isBlank()) {
                        throw new BusinessException(503, "AI 生图成功但未返回图片地址");
                    }
                    return url;
                }
                if ("FAILED".equals(status) || "CANCELED".equals(status) || "UNKNOWN".equals(status)) {
                    log.error("文生图任务失败 taskId={} code={} msg={}", taskId,
                            out.path("code").asText(""), out.path("message").asText(""));
                    throw new BusinessException(503, "AI 生图失败，请调整后重试");
                }
            } catch (BusinessException e) {
                throw e;
            } catch (Exception e) {
                log.warn("文生图轮询异常（第{}次）：{}", i + 1, e.getMessage());
            }
        }
        throw new BusinessException(503, "AI 生图超时，请稍后重试");
    }

    private String brief(String text) {
        return text == null ? "" : text.length() > 300 ? text.substring(0, 300) + "..." : text;
    }
}
