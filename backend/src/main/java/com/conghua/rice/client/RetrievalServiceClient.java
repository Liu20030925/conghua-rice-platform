package com.conghua.rice.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class RetrievalServiceClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${retrieval.base-url}")
    private String baseUrl;

    @Value("${retrieval.timeout}")
    private int timeout;

    @Value("${app.internal-token}")
    private String internalToken;

    public RetrievalServiceClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(5000);
        this.restTemplate = new RestTemplate(factory);
    }

    public List<SearchHit> search(List<Double> vector, int topK) {
        Map<String, Object> body = Map.of("vector", vector, "top_k", topK);
        JsonNode root = post("/search", body);
        List<SearchHit> hits = new ArrayList<>();
        JsonNode ids = root.path("ids");
        JsonNode scores = root.path("scores");
        for (int i = 0; i < ids.size(); i++) {
            hits.add(new SearchHit(ids.get(i).asLong(), scores.get(i).asDouble()));
        }
        return hits;
    }

    public void add(List<VectorItem> items) {
        post("/add", Map.of("items", items));
    }

    public void remove(List<Long> ids) {
        post("/remove", Map.of("ids", ids));
    }

    public void rebuild(List<VectorItem> items) {
        post("/rebuild", Map.of("items", items));
    }

    public boolean health() {
        try {
            HttpEntity<Void> entity = new HttpEntity<>(authHeaders());
            ResponseEntity<String> resp = restTemplate.exchange(
                    baseUrl + "/health",
                    org.springframework.http.HttpMethod.GET,
                    entity,
                    String.class);
            return resp.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            log.warn("检索服务不可用: {}", e.getMessage());
            return false;
        }
    }

    private JsonNode post(String path, Map<String, Object> body) {
        try {
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, authHeaders());
            ResponseEntity<String> resp = restTemplate.postForEntity(baseUrl + path, entity, String.class);
            return objectMapper.readTree(resp.getBody());
        } catch (Exception e) {
            log.error("检索服务调用失败: {}", e.getMessage());
            throw new RuntimeException("检索服务调用失败", e);
        }
    }

    private HttpHeaders authHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Internal-Token", internalToken);
        return headers;
    }

    @Data
    public static class SearchHit {
        private final Long id;
        private final Double score;
    }
}
