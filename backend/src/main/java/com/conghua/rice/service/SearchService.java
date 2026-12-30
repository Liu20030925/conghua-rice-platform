package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.conghua.rice.client.EmbeddingClient;
import com.conghua.rice.client.RetrievalServiceClient;
import com.conghua.rice.client.RetrievalServiceClient.SearchHit;
import com.conghua.rice.common.BusinessException;
import com.conghua.rice.dto.ArticleVO;
import com.conghua.rice.dto.SearchResultVO;
import com.conghua.rice.entity.Article;
import com.conghua.rice.entity.ArticleCategory;
import com.conghua.rice.entity.KbChunk;
import com.conghua.rice.entity.KbDocument;
import com.conghua.rice.entity.User;
import com.conghua.rice.mapper.ArticleCategoryMapper;
import com.conghua.rice.mapper.ArticleMapper;
import com.conghua.rice.mapper.KbChunkMapper;
import com.conghua.rice.mapper.KbDocumentMapper;
import com.conghua.rice.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 语义搜索 + 相关文章推荐
 * 通道一（语义）：查询向量化 → FAISS 检索知识库 / 文章向量余弦相似度
 * 通道二（降级）：数据库 LIKE 关键词匹配
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {

    private final EmbeddingClient embeddingClient;
    private final RetrievalServiceClient retrievalServiceClient;
    private final ArticleMapper articleMapper;
    private final ArticleCategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final KbChunkMapper kbChunkMapper;
    private final KbDocumentMapper kbDocumentMapper;

    @Value("${retrieval.top-k:6}")
    private int topK;

    /** 文章向量缓存：30 分钟刷新一次，避免每次搜索重复向量化 */
    private static final long VEC_TTL_MS = 30 * 60 * 1000L;
    /** 批量向量化单批条数：外部接口对 input 数组长度有上限，10 条稳妥 */
    private static final int EMBED_BATCH = 10;
    private final Map<Long, double[]> articleVecCache = new ConcurrentHashMap<>();
    private volatile long articleVecAt = 0L;

    /** 查询向量缓存：热门关键词重复搜索免调外部 Embedding API（外部调用是 /api/search 延迟主因） */
    private static final long QUERY_VEC_TTL_MS = 10 * 60 * 1000L;
    private static final int QUERY_VEC_CACHE_MAX = 64;
    private record CachedQueryVec(List<Double> vec, long cachedAt) {}
    private final Map<String, CachedQueryVec> queryVecCache = new ConcurrentHashMap<>();

    private List<Double> embedQueryCached(String kw) {
        CachedQueryVec hit = queryVecCache.get(kw);
        if (hit != null && System.currentTimeMillis() - hit.cachedAt() < QUERY_VEC_TTL_MS) {
            return hit.vec();
        }
        List<Double> vec = embeddingClient.embed(kw);
        if (queryVecCache.size() >= QUERY_VEC_CACHE_MAX) {
            // 简单防膨胀：满则整体清空（命中以近期热门词为主，代价可忽略）
            queryVecCache.clear();
        }
        queryVecCache.put(kw, new CachedQueryVec(vec, System.currentTimeMillis()));
        return vec;
    }

    // ==================== 全站语义搜索 ====================

    /**
     * 启动后在后台预热文章向量。
     *
     * <p>不预热的话，上线后第一次搜索要把全部已发布文章送去向量化（24 篇 = 3 次外部调用，
     * 加上查询本身共 4 次串行），实测可超过 15 秒，用户看到的就是"搜索转圈半天"。
     * 放到后台线程做，失败也只是日志告警，搜索会自动降级为关键词匹配。</p>
     */
    @EventListener(ApplicationReadyEvent.class)
    public void warmUpArticleVectors() {
        CompletableFuture.runAsync(() -> {
            try {
                List<Article> published = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                        .eq(Article::getStatus, 1));
                if (published.isEmpty()) {
                    return;
                }
                ensureArticleVectors(published);
                log.info("文章向量预热完成：{} 篇", published.size());
            } catch (Exception e) {
                log.warn("文章向量预热失败（不影响关键词搜索）：{}", e.getMessage());
            }
        });
    }

    public SearchResultVO search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            throw new BusinessException("搜索关键词不能为空");
        }
        String kw = keyword.trim();
        if (kw.length() > 60) {
            kw = kw.substring(0, 60);
        }

        boolean semantic = false;
        List<Double> queryVec = null;
        try {
            queryVec = embedQueryCached(kw);
            semantic = true;
        } catch (Exception e) {
            log.warn("查询向量化失败，降级为关键词搜索: {}", e.getMessage());
        }

        return new SearchResultVO(searchArticles(kw, queryVec), searchKnowledge(kw, queryVec), semantic);
    }

    /** 文章搜索：语义相似度 + 标题关键词双通道合并 */
    private List<SearchResultVO.ArticleHit> searchArticles(String kw, List<Double> queryVec) {
        List<Article> published = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, 1));

        Map<Long, Double> best = new LinkedHashMap<>();
        if (queryVec != null && !published.isEmpty()) {
            try {
                Map<Long, double[]> vecs = ensureArticleVectors(published);
                double[] q = toPrim(queryVec);
                for (Article a : published) {
                    double[] v = vecs.get(a.getId());
                    if (v != null) {
                        double s = cosine(q, v);
                        if (s >= 0.35) {
                            best.put(a.getId(), s);
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("文章语义搜索失败，降级关键词: {}", e.getMessage());
            }
        }

        // 关键词通道：标题/摘要命中则并入（语义分数 + 0.05 提权）
        List<Article> likeHits = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, 1)
                .and(w -> w.like(Article::getTitle, kw).or().like(Article::getSummary, kw))
                .last("limit 10"));
        for (Article a : likeHits) {
            best.merge(a.getId(), 0.6, Math::max);
        }

        List<Long> topIds = best.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(8)
                .map(Map.Entry::getKey)
                .toList();
        if (topIds.isEmpty()) {
            return List.of();
        }

        List<Article> picked = published.stream().filter(a -> topIds.contains(a.getId())).toList();
        Map<Long, String> cats = categoryNameMap(picked);
        Map<Long, String> authors = authorNameMap(picked);
        List<SearchResultVO.ArticleHit> hits = new ArrayList<>();
        for (Article a : picked) {
            hits.add(new SearchResultVO.ArticleHit(
                    ArticleVO.from(a, cats.getOrDefault(a.getCategoryId(), ""), authors.getOrDefault(a.getAuthorId(), "")),
                    round2(best.get(a.getId()))));
        }
        hits.sort(Comparator.comparingDouble(h -> -h.score()));
        return hits;
    }

    /** 知识库搜索：FAISS 向量检索 → 按文档聚合取最高分；失败降级 LIKE */
    private List<SearchResultVO.KnowledgeHit> searchKnowledge(String kw, List<Double> queryVec) {
        Map<Long, Double> docScores = new LinkedHashMap<>();
        Map<Long, String> docSnippet = new HashMap<>();
        try {
            if (queryVec != null) {
                List<SearchHit> hits = retrievalServiceClient.search(queryVec, topK * 2);
                List<Long> chunkIds = hits.stream().map(SearchHit::getId).toList();
                if (!chunkIds.isEmpty()) {
                    List<KbChunk> chunks = kbChunkMapper.selectByIds(chunkIds).stream()
                            .filter(c -> c.getIsValid() != null && c.getIsValid() == 1)
                            .toList();
                    for (SearchHit hit : hits) {
                        chunks.stream().filter(c -> c.getId().equals(hit.getId())).findFirst().ifPresent(c -> {
                            // document_id 为空的历史切片跳过：Map.merge 对 null key 抛 NPE
                            if (c.getDocumentId() == null) {
                                return;
                            }
                            docScores.merge(c.getDocumentId(), hit.getScore() == null ? 0 : hit.getScore(), Math::max);
                            docSnippet.putIfAbsent(c.getDocumentId(), snippet(c.getContent()));
                        });
                    }
                }
            }
        } catch (Exception e) {
            log.warn("知识库向量检索失败，降级 LIKE: {}", e.getMessage());
        }

        // 降级/补充：LIKE 命中的文档以 0.55 分并入
        List<KbChunk> likeChunks = kbChunkMapper.selectList(new LambdaQueryWrapper<KbChunk>()
                .eq(KbChunk::getIsValid, 1)
                .like(KbChunk::getContent, kw)
                .last("limit 5"));
        for (KbChunk c : likeChunks) {
            if (c.getDocumentId() == null) {
                continue;
            }
            docScores.merge(c.getDocumentId(), 0.55, Math::max);
            docSnippet.putIfAbsent(c.getDocumentId(), snippet(c.getContent()));
        }

        List<Map.Entry<Long, Double>> topDocs = docScores.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(6)
                .toList();
        // 批量取文档（只取展示列），替代逐文档 selectById
        Map<Long, KbDocument> docMap = new HashMap<>();
        if (!topDocs.isEmpty()) {
            for (KbDocument d : kbDocumentMapper.selectList(new LambdaQueryWrapper<KbDocument>()
                    .select(KbDocument::getId, KbDocument::getTitle, KbDocument::getSourceUnit)
                    .in(KbDocument::getId, topDocs.stream().map(Map.Entry::getKey).toList()))) {
                docMap.put(d.getId(), d);
            }
        }
        List<SearchResultVO.KnowledgeHit> result = new ArrayList<>();
        for (Map.Entry<Long, Double> e : topDocs) {
            KbDocument doc = docMap.get(e.getKey());
            if (doc != null) {
                result.add(new SearchResultVO.KnowledgeHit(
                        doc.getTitle(), docSnippet.getOrDefault(e.getKey(), ""),
                        round2(e.getValue()), doc.getSourceUnit()));
            }
        }
        return result;
    }

    // ==================== 相关文章推荐 ====================

    public List<ArticleVO> related(Long articleId, int limit) {
        Article target = articleMapper.selectById(articleId);
        if (target == null || target.getStatus() == null || target.getStatus() != 1) {
            return List.of();
        }
        List<Article> published = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, 1)
                .ne(Article::getId, articleId));
        if (published.isEmpty()) {
            return List.of();
        }
        try {
            List<Article> toEmbed = new ArrayList<>(published);
            toEmbed.add(target);
            Map<Long, double[]> vecs = ensureArticleVectors(toEmbed);
            double[] t = vecs.get(articleId);
            if (t == null) {
                t = toPrim(embeddingClient.embed(vecText(target)));
            }
            record Scored(Article a, double s) {
            }
            List<Scored> scored = new ArrayList<>();
            double[] finalT = t;
            for (Article a : published) {
                double[] v = vecs.get(a.getId());
                double s = v == null ? 0 : cosine(finalT, v);
                // 同分类小幅加权
                if (a.getCategoryId() != null && a.getCategoryId().equals(target.getCategoryId())) {
                    s += 0.03;
                }
                scored.add(new Scored(a, s));
            }
            scored.sort(Comparator.comparingDouble(x -> -x.s()));
            List<Article> top = scored.stream().limit(limit).map(Scored::a).toList();
            Map<Long, String> cats = categoryNameMap(top);
            Map<Long, String> authors = authorNameMap(top);
            return top.stream()
                    .map(x -> ArticleVO.from(x, cats.getOrDefault(x.getCategoryId(), ""), authors.getOrDefault(x.getAuthorId(), "")))
                    .toList();
        } catch (Exception e) {
            log.warn("相关文章推荐失败，降级同分类: {}", e.getMessage());
            int safeLimit = Math.max(1, Math.min(limit, 50));
            List<Article> fallback = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                    .eq(Article::getStatus, 1)
                    .ne(Article::getId, articleId)
                    .eq(target.getCategoryId() != null, Article::getCategoryId, target.getCategoryId())
                    .last("limit " + safeLimit));
            Map<Long, String> fbCats = categoryNameMap(fallback);
            Map<Long, String> fbAuthors = authorNameMap(fallback);
            return fallback.stream()
                    .map(a -> ArticleVO.from(a,
                            fbCats.getOrDefault(a.getCategoryId(), ""),
                            fbAuthors.getOrDefault(a.getAuthorId(), "")))
                    .toList();
        }
    }

    // ==================== 内部工具 ====================

    /**
     * 全部已发布文章向量化（带 TTL 缓存）。
     *
     * <p>两个触发条件：缓存过期，或缓存里缺少本次要用的文章（新发布文章必须能搜到）。
     * 需要向量化的文本一次性批量提交（每批 {@value #EMBED_BATCH} 条），
     * 避免逐条外部调用把首次搜索拖成十几秒。</p>
     */
    private Map<Long, double[]> ensureArticleVectors(List<Article> articles) {
        long now = System.currentTimeMillis();
        boolean expired = articleVecCache.isEmpty() || now - articleVecAt > VEC_TTL_MS;

        List<Article> todo = new ArrayList<>();
        for (Article a : articles) {
            if (expired || !articleVecCache.containsKey(a.getId())) {
                todo.add(a);
            }
        }
        if (todo.isEmpty()) {
            return articleVecCache;
        }

        for (int i = 0; i < todo.size(); i += EMBED_BATCH) {
            List<Article> slice = todo.subList(i, Math.min(i + EMBED_BATCH, todo.size()));
            List<String> texts = slice.stream().map(this::vecText).toList();
            List<List<Double>> vecs = embeddingClient.embedAll(texts);
            if (vecs == null || vecs.size() != slice.size()) {
                throw new IllegalStateException("向量化返回条数不一致");
            }
            for (int j = 0; j < slice.size(); j++) {
                articleVecCache.put(slice.get(j).getId(), toPrim(vecs.get(j)));
            }
        }
        articleVecAt = now;
        return articleVecCache;
    }

    private String vecText(Article a) {
        String body = a.getContent() == null ? "" : stripHtml(a.getContent());
        if (body.length() > 500) {
            body = body.substring(0, 500);
        }
        return (a.getTitle() == null ? "" : a.getTitle()) + " "
                + (a.getSummary() == null ? "" : a.getSummary()) + " " + body;
    }

    private String stripHtml(String html) {
        return html.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
    }

    private String snippet(String content) {
        if (content == null) {
            return "";
        }
        String text = stripHtml(content);
        return text.length() > 110 ? text.substring(0, 110) + "…" : text;
    }

    private double cosine(double[] a, double[] b) {
        int n = Math.min(a.length, b.length);
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < n; i++) {
            dot += a[i] * b[i];
            na += a[i] * a[i];
            nb += b[i] * b[i];
        }
        return na == 0 || nb == 0 ? 0 : dot / (Math.sqrt(na) * Math.sqrt(nb));
    }

    private double[] toPrim(List<Double> list) {
        if (list == null) {
            return new double[0];
        }
        double[] arr = new double[list.size()];
        for (int i = 0; i < arr.length; i++) {
            Double v = list.get(i);
            arr[i] = v == null ? 0 : v;
        }
        return arr;
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    /** 批量查分类名：一次 IN 查询替代 N 次 selectById */
    private Map<Long, String> categoryNameMap(List<Article> articles) {
        List<Long> ids = articles.stream()
                .map(Article::getCategoryId)
                .filter(id -> id != null)
                .distinct()
                .toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> map = new HashMap<>();
        for (ArticleCategory c : categoryMapper.selectList(new LambdaQueryWrapper<ArticleCategory>()
                .select(ArticleCategory::getId, ArticleCategory::getName).in(ArticleCategory::getId, ids))) {
            map.put(c.getId(), c.getName());
        }
        return map;
    }

    /** 批量查作者名：一次 IN 查询替代 N 次 selectById */
    private Map<Long, String> authorNameMap(List<Article> articles) {
        List<Long> ids = articles.stream()
                .map(Article::getAuthorId)
                .filter(id -> id != null)
                .distinct()
                .toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> map = new HashMap<>();
        for (User u : userMapper.selectList(new LambdaQueryWrapper<User>()
                .select(User::getId, User::getNickname, User::getUsername).in(User::getId, ids))) {
            map.put(u.getId(), u.getNickname() != null && !u.getNickname().isBlank()
                    ? u.getNickname() : u.getUsername());
        }
        return map;
    }
}
