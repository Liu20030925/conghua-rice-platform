package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.conghua.rice.client.LlmClient;
import com.conghua.rice.common.RedisKeys;
import com.conghua.rice.entity.KbChunk;
import com.conghua.rice.entity.KbDocument;
import com.conghua.rice.mapper.KbChunkMapper;
import com.conghua.rice.mapper.KbDocumentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 稻事日历
 * 每天从知识库确定性挑选一段"今日稻事"素材（同一天内容稳定），
 * 千问生成一句话讲解，Redis 缓存至当日结束；失败降级为素材摘要。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RiceCalendarService {

    private final KbChunkMapper kbChunkMapper;
    private final KbDocumentMapper kbDocumentMapper;
    private final LlmClient llmClient;
    private final StringRedisTemplate redisTemplate;

    private static final String SYSTEM =
            "你是从化香米知识科普平台的『稻事日历』主笔，擅长用温暖有画面感的中文把农业知识讲成一段引人入胜的小短文。";

    public Map<String, Object> today() {
        String date = LocalDate.now().toString();
        String cacheKey = RedisKeys.RICE_CALENDAR + date;
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return fromJson(cached, date);
        }
        return build(date, cacheKey);
    }

    private Map<String, Object> build(String date, String cacheKey) {
        // 确定性挑选：以日期为种子，同一天永远选中同一段素材
        List<KbChunk> chunks = kbChunkMapper.selectList(new LambdaQueryWrapper<KbChunk>()
                .eq(KbChunk::getIsValid, 1)
                .isNotNull(KbChunk::getContent)
                .last("limit 300"));
        if (chunks.isEmpty()) {
            Map<String, Object> empty = baseMap(date, "暂无稻事", "知识库整理中，明天再来看看吧。", false);
            return empty;
        }

        // 单飞锁：该接口公开且无鉴权，缓存失效瞬间可能被并发打爆 LLM；
        // 只放行一个线程生成，其余线程短暂等待后读缓存，超时则降级为素材摘要
        String lockKey = "rice:calendar:lock:" + date;
        Boolean locked = null;
        try {
            locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", Duration.ofSeconds(60));
        } catch (Exception e) {
            log.warn("稻事日历单飞锁获取失败(Redis 异常): {}", e.getMessage());
        }
        if (locked != Boolean.TRUE) {
            // 未抢到锁：轮询等别人把缓存写好（最多 4 秒）
            for (int i = 0; i < 8; i++) {
                try {
                    Thread.sleep(500);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
                String ready = redisTemplate.opsForValue().get(cacheKey);
                if (ready != null) {
                    return fromJson(ready, date);
                }
            }
            // 等不到就先用降级文案，不让公开接口阻塞几十秒
            List<KbChunk> quick = kbChunkMapper.selectList(new LambdaQueryWrapper<KbChunk>()
                    .eq(KbChunk::getIsValid, 1)
                    .isNotNull(KbChunk::getContent)
                    .last("limit 50"));
            if (!quick.isEmpty()) {
                long seed = LocalDate.now().toEpochDay() * 31 + quick.size();
                KbChunk c = quick.get((int) (Math.abs(seed) % quick.size()));
                String ex = plain(c.getContent());
                if (ex.length() > 150) {
                    ex = ex.substring(0, 150) + "…";
                }
                Map<String, Object> m = baseMap(date, "今日稻事", ex, false);
                m.put("advice", fallback("今日稻事"));
                m.put("sourceUnit", "");
                return m;
            }
            return baseMap(date, "暂无稻事", "知识库整理中，明天再来看看吧。", false);
        }

        long seed = LocalDate.now().toEpochDay() * 31 + chunks.size();
        KbChunk chunk = chunks.get((int) (Math.abs(seed) % chunks.size()));
        KbDocument doc = kbDocumentMapper.selectById(chunk.getDocumentId());

        String excerpt = plain(chunk.getContent());
        if (excerpt.length() > 150) {
            excerpt = excerpt.substring(0, 150) + "…";
        }
        String title = doc != null && doc.getTitle() != null ? doc.getTitle() : "从化稻事";

        // 千问生成讲解，缓存至当日 24 点
        String advice;
        boolean fromAi = false;
        try {
            String prompt = "以下是今天要播报的稻米知识素材：\n【" + title + "】" + excerpt + "\n\n" +
                    "请为『今日稻事』栏目写一段播报：\n" +
                    "1. 用一句话点出今天这段知识最有趣的核心（40 字以内）；\n" +
                    "2. 再给一条今天可以做的小事或实用建议（30 字以内）。\n" +
                    "总字数 80 字以内，语气亲切自然，直接输出正文，不要任何格式标记。";
            advice = llmClient.chat(SYSTEM, prompt);
            if (advice != null && !advice.isBlank()) {
                advice = advice.trim();
                fromAi = true;
            } else {
                advice = fallback(title);
            }
        } catch (Exception e) {
            log.warn("稻事日历 AI 讲解生成失败，降级模板: {}", e.getMessage());
            advice = fallback(title);
        }

        Map<String, Object> result = baseMap(date, title, excerpt, fromAi);
        result.put("advice", advice);
        result.put("sourceUnit", doc == null || doc.getSourceUnit() == null ? "" : doc.getSourceUnit());
        try {
            LocalDateTime midnight = LocalDate.now().plusDays(1).atTime(LocalTime.MIN);
            redisTemplate.opsForValue().set(cacheKey, toJson(title, excerpt, advice, fromAi, result),
                    Duration.between(LocalDateTime.now(), midnight));
        } catch (Exception e) {
            log.warn("稻事日历缓存写入失败: {}", e.getMessage());
        }
        return result;
    }

    private String fallback(String title) {
        return "今天稻事的关键词藏在「" + title + "」里，读一读这段知识，把香米的门道再摸深一点。";
    }

    private Map<String, Object> baseMap(String date, String title, String excerpt, boolean fromAi) {
        Map<String, Object> m = new HashMap<>();
        m.put("date", date);
        m.put("title", title);
        m.put("excerpt", excerpt);
        m.put("fromAi", fromAi);
        return m;
    }

    private String plain(String content) {
        if (content == null) return "";
        return content.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
    }

    private String toJson(String title, String excerpt, String advice, boolean fromAi, Map<String, Object> full) {
        // 简化 JSON 组装（字段均为内部受控文本，做基本转义）
        java.util.function.Function<String, String> esc = (String s) -> s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "");
        return "{\"title\":\"" + esc.apply(title) + "\",\"excerpt\":\"" + esc.apply(excerpt)
                + "\",\"advice\":\"" + esc.apply(advice) + "\",\"fromAi\":" + fromAi
                + ",\"sourceUnit\":\"" + esc.apply((String) full.get("sourceUnit")) + "\"}";
    }

    private Map<String, Object> fromJson(String json, String date) {
        Map<String, Object> m = new HashMap<>();
        m.put("date", date);
        m.put("title", extract(json, "title"));
        m.put("excerpt", extract(json, "excerpt"));
        m.put("advice", extract(json, "advice"));
        m.put("sourceUnit", extract(json, "sourceUnit"));
        // 使用缓存里记录的真实 AI 标记，而不是一律当作 AI 生成
        String raw = extractRaw(json, "fromAi");
        m.put("fromAi", Boolean.parseBoolean(raw));
        return m;
    }

    /** 提取 JSON 中非字符串字段的原样文本（供布尔值解析） */
    private String extractRaw(String json, String key) {
        int k = json.indexOf("\"" + key + "\":");
        if (k < 0) {
            return "";
        }
        int start = k + key.length() + 3;
        int end = json.indexOf(',', start);
        return end < 0 ? json.substring(start).trim() : json.substring(start, end).trim();
    }

    private String extract(String json, String key) {
        int k = json.indexOf("\"" + key + "\":\"");
        if (k < 0) return "";
        int start = k + key.length() + 4;
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '\\' && i + 1 < json.length()) {
                char n = json.charAt(++i);
                sb.append(n == 'n' ? '\n' : n);
                continue;
            }
            if (c == '"') break;
            sb.append(c);
        }
        return sb.toString();
    }
}
