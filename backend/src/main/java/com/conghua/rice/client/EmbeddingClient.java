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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmbeddingClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${llm.base-url}")
    private String baseUrl;

    @Value("${llm.api-key}")
    private String apiKey;

    @Value("${llm.embedding-model}")
    private String embeddingModel;

    @Value("${app.embedding-dim}")
    private int embeddingDim;

    public List<Double> embed(String text) {
        return embedAll(List.of(text)).get(0);
    }

    /**
     * 批量向量化：一次 HTTP 请求完成 N 条文本。
     *
     * <p>搜索/相关推荐需要给全部已发布文章建向量，逐条调用会让首次搜索产生 N 次外部请求
     * （串行 TLS + 模型推理），冷启动时能把接口拖到十几秒。批量接口把 N 次压成 1 次。</p>
     */
    public List<List<Double>> embedAll(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            return List.of();
        }
        Map<String, Object> body = Map.of(
                "model", embeddingModel,
                "input", texts,
                "dimensions", embeddingDim);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        try {
            ResponseEntity<String> resp = restTemplate.postForEntity(
                    baseUrl + "/embeddings",
                    new HttpEntity<>(body, headers),
                    String.class);
            JsonNode root = objectMapper.readTree(resp.getBody());
            JsonNode data = root.path("data");
            if (!data.isArray() || data.isEmpty()) {
                log.error("Embedding 返回异常响应：{}", brief(resp.getBody()));
                throw new BusinessException(503, "向量化服务返回异常，请稍后重试");
            }
            if (data.size() != texts.size()) {
                log.error("Embedding 返回条数不符：请求 {} 条，返回 {} 条", texts.size(), data.size());
                throw new BusinessException(503, "向量化服务返回条数不一致，请稍后重试");
            }
            List<List<Double>> vectors = new ArrayList<>(java.util.Collections.nCopies(texts.size(), (List<Double>) null));
            int fallbackPos = 0;
            for (JsonNode item : data) {
                JsonNode embedding = item.path("embedding");
                List<Double> vector = new ArrayList<>(embedding.size());
                for (JsonNode n : embedding) {
                    vector.add(n.asDouble());
                }
                // 维度不符会让 FAISS 检索悄悄全错，必须在入口拦住
                if (vector.size() != embeddingDim) {
                    log.error("Embedding 维度不符：期望 {}，实际 {}", embeddingDim, vector.size());
                    throw new BusinessException(503, "向量化维度与配置不一致，请检查 embedding 模型");
                }
                // 兼容端点不保证返回顺序，按 index 回填；无 index 时按出现顺序
                int idx = item.has("index") ? item.get("index").asInt() : fallbackPos;
                if (idx < 0 || idx >= vectors.size()) {
                    idx = fallbackPos;
                }
                vectors.set(idx, vector);
                fallbackPos++;
            }
            if (vectors.contains(null)) {
                log.error("Embedding 返回结果缺失部分向量，请求 {} 条", texts.size());
                throw new BusinessException(503, "向量化服务返回结果不完整，请稍后重试");
            }
            return vectors;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用Embedding失败：{}", e.getMessage());
            throw new BusinessException(500, "向量化服务调用失败，请检查 API Key 配置");
        }
    }

    private String brief(String text) {
        if (text == null) {
            return "";
        }
        return text.length() > 300 ? text.substring(0, 300) + "..." : text;
    }
}
