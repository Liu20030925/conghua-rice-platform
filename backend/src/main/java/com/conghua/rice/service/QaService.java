package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.conghua.rice.client.EmbeddingClient;
import com.conghua.rice.client.LlmClient;
import com.conghua.rice.client.RetrievalServiceClient;
import com.conghua.rice.client.RetrievalServiceClient.SearchHit;
import com.conghua.rice.common.BusinessException;
import com.conghua.rice.common.Prompts;
import com.conghua.rice.common.RedisKeys;
import com.conghua.rice.dto.Citation;
import com.conghua.rice.dto.QaAnswerVO;
import com.conghua.rice.dto.QaCacheEntry;
import com.conghua.rice.entity.KbChunk;
import com.conghua.rice.entity.KbDocument;
import com.conghua.rice.entity.QaRecord;
import com.conghua.rice.mapper.KbChunkMapper;
import com.conghua.rice.mapper.KbDocumentMapper;
import com.conghua.rice.mapper.QaRecordMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class QaService {

    private final EmbeddingClient embeddingClient;
    private final RetrievalServiceClient retrievalServiceClient;
    private final LlmClient llmClient;
    private final KbChunkMapper kbChunkMapper;
    private final KbDocumentMapper kbDocumentMapper;
    private final QaRecordMapper qaRecordMapper;
    private final SensitiveWordService sensitiveWordService;
    private final KbService kbService;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Value("${retrieval.top-k}")
    private int topK;

    public QaAnswerVO ask(Long userId, String question) {
        if (question == null || question.isBlank()) {
            throw new BusinessException("问题不能为空");
        }
        long start = System.currentTimeMillis();

        String hash = sha256(question);
        String cacheKey = RedisKeys.qaCacheKey(hash, kbService.currentVersion());
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            try {
                QaCacheEntry entry = objectMapper.readValue(cached, QaCacheEntry.class);
                if (entry != null && entry.getVo() != null && entry.getVo().getAnswer() != null) {
                    // 命中缓存也要落一条本次记录：保证“我的历史”与看板统计不漏记，
                    // 并且不把首次提问者的 qaId 带回给当前用户
                    QaAnswerVO vo = entry.getVo();
                    vo.setQaId(insertRecord(userId, question, entry.getChunkIds(), vo, start).getId());
                    return vo;
                }
                log.info("问答缓存格式已过期，忽略并重新生成");
            } catch (Exception e) {
                log.warn("问答缓存反序列化失败，忽略缓存", e);
            }
        }

        QaAnswerVO vo = new QaAnswerVO();
        vo.setAiLabel(1);
        boolean degraded = false;
        String retrievedChunkIds = "";

        try {
            List<Double> vector = embeddingClient.embed(question);
            List<SearchHit> hits = retrievalServiceClient.search(vector, topK);
            List<KbChunk> chunks = loadValidChunks(hits.stream().map(SearchHit::getId).toList());

            RetrievalContext ctx = buildContext(chunks);
            String answer;
            if (ctx.chunkText.isEmpty()) {
                answer = "未检索到相关信息。";
            } else {
                answer = llmClient.chat(Prompts.RAG_SYSTEM, Prompts.ragUser(ctx.chunkText, question));
            }

            List<String> hitWords = sensitiveWordService.hitWords(answer);
            if (!hitWords.isEmpty()) {
                vo.setSafetyStatus(2);
                answer = "您的问题涉及暂无法回复的内容，已提交人工复核。";
            } else {
                vo.setSafetyStatus(1);
            }
            vo.setAnswer(answer);
            vo.setCitations(ctx.citations);
            retrievedChunkIds = ctx.chunkIds;
        } catch (Exception e) {
            log.warn("RAG主流程失败，降级为全文检索: {}", e.getMessage());
            degraded = true;
            vo.setAnswer(fullTextBaseline(question));
            vo.setCitations(List.of());
            vo.setSafetyStatus(1);
        }

        vo.setDegraded(degraded);

        vo.setQaId(insertRecord(userId, question, retrievedChunkIds, vo, start).getId());
        try {
            redisTemplate.opsForValue().set(cacheKey,
                    objectMapper.writeValueAsString(new QaCacheEntry(vo, retrievedChunkIds)),
                    Duration.ofSeconds(1800));
        } catch (Exception e) {
            log.warn("问答缓存写入失败", e);
        }
        return vo;
    }

    /** 落一条问答记录：正常路径与缓存命中共用，保证历史与看板统计不漏记 */
    private QaRecord insertRecord(Long userId, String question, String chunkIds, QaAnswerVO vo, long start) {
        QaRecord record = new QaRecord();
        record.setUserId(userId);
        record.setQuestion(question);
        record.setRetrievedChunkIds(chunkIds == null ? "" : chunkIds);
        record.setAnswer(vo.getAnswer());
        try {
            record.setCitations(objectMapper.writeValueAsString(vo.getCitations()));
        } catch (Exception ignored) {
        }
        record.setAiLabel(vo.getAiLabel());
        record.setSafetyStatus(vo.getSafetyStatus());
        record.setResponseTime((int) (System.currentTimeMillis() - start));
        record.setUserFeedback(0);
        qaRecordMapper.insert(record);
        return record;
    }

    public Page<QaRecord> history(Long userId, long pageNum, long pageSize) {
        return qaRecordMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<QaRecord>()
                        .eq(QaRecord::getUserId, userId)
                        .orderByDesc(QaRecord::getCreateTime));
    }

    public void feedback(Long userId, Long qaId, Integer feedback, String note) {
        QaRecord record = qaRecordMapper.selectById(qaId);
        if (record == null) {
            throw new BusinessException("问答记录不存在");
        }
        if (userId == null || !userId.equals(record.getUserId())) {
            throw new BusinessException(403, "只能反馈自己的问答记录");
        }
        record.setUserFeedback(feedback);
        record.setFeedbackNote(note);
        qaRecordMapper.updateById(record);
    }

    public List<QaRecord> negativeFeedbackStats() {
        return qaRecordMapper.selectList(new LambdaQueryWrapper<QaRecord>()
                .in(QaRecord::getUserFeedback, 2, 3)
                .orderByDesc(QaRecord::getCreateTime)
                .last("limit 100"));
    }

    private List<KbChunk> loadValidChunks(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<KbChunk> chunks = kbChunkMapper.selectByIds(ids);
        return chunks.stream().filter(c -> c.getIsValid() != null && c.getIsValid() == 1).toList();
    }

    private RetrievalContext buildContext(List<KbChunk> chunks) {
        RetrievalContext ctx = new RetrievalContext();
        // 防御：document_id 为空的历史数据不参与建上下文，避免 NPE 与“未知文档”噪声
        List<KbChunk> usable = chunks.stream().filter(c -> c.getDocumentId() != null).toList();
        if (usable.isEmpty()) {
            return ctx;
        }
        // 批量取文档（只取引用所需列），替代逐文档 selectById；保持切片出现顺序
        Map<Long, KbDocument> found = new LinkedHashMap<>();
        List<Long> docIds = usable.stream().map(KbChunk::getDocumentId).distinct().toList();
        for (KbDocument d : kbDocumentMapper.selectList(new LambdaQueryWrapper<KbDocument>()
                .select(KbDocument::getId, KbDocument::getTitle, KbDocument::getSourceUnit, KbDocument::getSourceUrl)
                .in(KbDocument::getId, docIds))) {
            found.put(d.getId(), d);
        }
        Map<Long, KbDocument> docMap = new LinkedHashMap<>();
        for (Long docId : docIds) {
            docMap.put(docId, found.get(docId));
        }

        StringBuilder sb = new StringBuilder();
        List<Citation> citations = new ArrayList<>();
        List<String> chunkIdStrs = new ArrayList<>();
        int num = 1;
        for (Map.Entry<Long, KbDocument> entry : docMap.entrySet()) {
            KbDocument doc = entry.getValue();
            String title = doc == null ? "未知文档" : doc.getTitle();
            String snippet = "";
            for (KbChunk c : usable) {
                if (c.getDocumentId().equals(entry.getKey())) {
                    if (snippet.isEmpty()) {
                        snippet = plainSnippet(c.getContent());
                    }
                    sb.append("【").append(num).append("】《").append(title).append("》\n")
                            .append(c.getContent()).append("\n\n");
                    chunkIdStrs.add(String.valueOf(c.getId()));
                }
            }
            citations.add(new Citation(num, title,
                    doc == null ? "" : doc.getSourceUnit(),
                    doc == null ? "" : doc.getSourceUrl(),
                    entry.getKey(), snippet));
            num++;
        }
        ctx.chunkText = sb.toString();
        ctx.citations = citations;
        ctx.chunkIds = String.join(",", chunkIdStrs);
        return ctx;
    }

    /** 命中片段：去掉标签、压掉空白，截 180 字，供前端“点开看依据” */
    private String plainSnippet(String content) {
        if (content == null) {
            return "";
        }
        String t = content.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
        return t.length() > 180 ? t.substring(0, 180) + "…" : t;
    }

    // ==================== 知识缺口（管理端） ====================

    /**
     * 把“用户点了不满意”和“检索为空”的提问聚成补洞清单：
     * 同一问题归一后合并计数，按次数倒序，给出建议动作（补文档 / 补片段改答案）。
     */
    public Map<String, Object> knowledgeGaps() {
        List<QaRecord> recent = qaRecordMapper.selectList(new LambdaQueryWrapper<QaRecord>()
                .orderByDesc(QaRecord::getCreateTime)
                .last("limit 500"));
        Map<String, Map<String, Object>> grouped = new LinkedHashMap<>();
        int negative = 0;
        int emptyHit = 0;
        for (QaRecord r : recent) {
            String q = r.getQuestion();
            if (q == null || q.isBlank()) {
                continue;
            }
            boolean isNegative = r.getUserFeedback() != null && (r.getUserFeedback() == 2 || r.getUserFeedback() == 3);
            boolean isEmptyHit = (r.getRetrievedChunkIds() == null || r.getRetrievedChunkIds().isBlank())
                    || (r.getAnswer() != null && r.getAnswer().startsWith("未检索到"));
            if (!isNegative && !isEmptyHit) {
                continue;
            }
            if (isNegative) {
                negative++;
            }
            if (isEmptyHit) {
                emptyHit++;
            }
            String key = normalizeQuestion(q);
            final String raw = q.trim();
            Map<String, Object> item = grouped.computeIfAbsent(key, k -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("question", raw);
                m.put("count", 0);
                m.put("negative", 0);
                m.put("emptyHit", 0);
                m.put("lastTime", null);
                m.put("sample", "");
                return m;
            });
            item.put("count", (Integer) item.get("count") + 1);
            if (isNegative) {
                item.put("negative", (Integer) item.get("negative") + 1);
            }
            if (isEmptyHit) {
                item.put("emptyHit", (Integer) item.get("emptyHit") + 1);
            }
            if (item.get("lastTime") == null) {
                item.put("lastTime", r.getCreateTime());
                item.put("sample", shortText(r.getAnswer(), 60));
            }
        }
        List<Map<String, Object>> gaps = new ArrayList<>(grouped.values());
        for (Map<String, Object> g : gaps) {
            int emptyCount = (Integer) g.get("emptyHit");
            int negCount = (Integer) g.get("negative");
            g.put("advice", emptyCount >= negCount
                    ? "检索未命中 · 补一篇知识库文档"
                    : "答非所问 · 补片段或重写答案");
        }
        gaps.sort((a, b) -> (Integer) b.get("count") - (Integer) a.get("count"));
        int realGapCount = gaps.size();
        if (gaps.size() > 20) {
            gaps = new ArrayList<>(gaps.subList(0, 20));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sampleSize", recent.size());
        result.put("negativeCount", negative);
        result.put("emptyHitCount", emptyHit);
        // gapCount 是真实缺口总数；shownCount 是本次下发条数，避免把截断值当成总数展示
        result.put("gapCount", realGapCount);
        result.put("shownCount", gaps.size());
        result.put("gaps", gaps);
        return result;
    }

    /** 归一化问题：去标点与空白，便于同一问题合并（保留原问题用于展示） */
    private String normalizeQuestion(String q) {
        String t = q.trim().replaceAll("[\\s？?。！!，,、；;：:\"'“”‘’（）()]+", "");
        return t.isEmpty() ? q.trim() : t.toLowerCase();
    }

    private String shortText(String s, int max) {
        if (s == null) {
            return "";
        }
        String t = s.replaceAll("\\s+", " ").trim();
        return t.length() > max ? t.substring(0, max) + "…" : t;
    }

    private String fullTextBaseline(String question) {
        List<KbChunk> chunks = kbChunkMapper.selectList(new LambdaQueryWrapper<KbChunk>()
                .eq(KbChunk::getIsValid, 1)
                .like(KbChunk::getContent, question.trim())
                .last("limit 3"));
        if (chunks.isEmpty()) {
            return "（降级模式）未检索到相关信息。";
        }
        StringBuilder sb = new StringBuilder("（降级模式）以下为知识库匹配到的内容：\n");
        for (KbChunk c : chunks) {
            sb.append("· ").append(c.getContent()).append("\n");
        }
        return sb.toString();
    }

    private String sha256(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.substring(0, 16);
        } catch (Exception e) {
            return Integer.toHexString(text.hashCode());
        }
    }

    private static class RetrievalContext {
        private String chunkText = "";
        private List<Citation> citations = List.of();
        private String chunkIds = "";
    }
}
