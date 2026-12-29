package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.conghua.rice.common.BusinessException;
import com.conghua.rice.common.RedisKeys;
import com.conghua.rice.dto.ArticleRequest;
import com.conghua.rice.dto.ArticleVO;
import com.conghua.rice.entity.Article;
import com.conghua.rice.entity.ArticleCategory;
import com.conghua.rice.entity.LikeFavorite;
import com.conghua.rice.entity.User;
import com.conghua.rice.mapper.ArticleCategoryMapper;
import com.conghua.rice.mapper.ArticleMapper;
import com.conghua.rice.mapper.LikeFavoriteMapper;
import com.conghua.rice.mapper.UserMapper;
import com.conghua.rice.security.UserContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleService {

    private final ArticleMapper articleMapper;
    private final ArticleCategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final LikeFavoriteMapper likeFavoriteMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public IPage<ArticleVO> pagePublished(long pageNum, long pageSize, Long categoryId, String keyword) {
        // 分页边界收紧：单页最多 100 条，防止恶意大值拉全表
        long safePageSize = Math.max(1, Math.min(pageSize, 100));
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, 1)
                .eq(categoryId != null, Article::getCategoryId, categoryId)
                .like(keyword != null && !keyword.isBlank(), Article::getTitle, keyword)
                .orderByDesc(Article::getCreateTime);
        Page<Article> page = articleMapper.selectPage(new Page<>(pageNum, safePageSize), wrapper);
        // 批量取分类/作者名（替代逐条 selectById 的 N+1 查询）
        Map<Long, String> cats = categoryNames(page.getRecords());
        Map<Long, String> authors = authorNames(page.getRecords());
        return page.convert(a -> ArticleVO.from(a, cats.get(a.getCategoryId()), authors.get(a.getAuthorId())));
    }

    public ArticleVO detail(Long id) {
        Article article = articleMapper.selectById(id);
        if (article == null || article.getStatus() == null || article.getStatus() != 1) {
            throw new BusinessException(404, "文章不存在或已下架");
        }
        article.setViewCount((article.getViewCount() == null ? 0 : article.getViewCount()) + 1);
        // 原子自增而非整行 updateById：并发阅读时不覆盖点赞/收藏计数，也不丢阅读量
        articleMapper.update(null, new LambdaUpdateWrapper<Article>()
                .eq(Article::getId, id)
                .setSql("view_count = COALESCE(view_count, 0) + 1"));
        return ArticleVO.from(article, categoryName(article.getCategoryId()), authorName(article.getAuthorId()));
    }

    @SuppressWarnings("unchecked")
    public List<ArticleVO> hot(int topN) {
        // 边界收紧：topN 限制在 1~50（int 类型已杜绝 SQL 注入，此处防滥用）
        int safeTopN = Math.max(1, Math.min(topN, 50));
        String key = RedisKeys.ARTICLE_HOT + safeTopN;
        String cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            try {
                return objectMapper.readValue(cached,
                        objectMapper.getTypeFactory().constructCollectionType(List.class, ArticleVO.class));
            } catch (Exception e) {
                log.warn("热门文章缓存反序列化失败", e);
            }
        }
        List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, 1)
                .orderByDesc(Article::getViewCount)
                .last("limit " + safeTopN));
        Map<Long, String> cats = categoryNames(articles);
        Map<Long, String> authors = authorNames(articles);
        List<ArticleVO> vos = articles.stream()
                .map(a -> ArticleVO.from(a, cats.get(a.getCategoryId()), authors.get(a.getAuthorId())))
                .collect(Collectors.toList());
        try {
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(vos), Duration.ofSeconds(600));
        } catch (Exception e) {
            log.warn("热门文章缓存写入失败", e);
        }
        return vos;
    }

    @Transactional(rollbackFor = Exception.class)
    public void like(Long articleId) {
        toggle(articleId, 1);
    }

    @Transactional(rollbackFor = Exception.class)
    public void favorite(Long articleId) {
        toggle(articleId, 2);
    }

    private void toggle(Long articleId, int type) {
        Long userId = UserContext.getUserId();
        Article article = articleMapper.selectById(articleId);
        if (article == null) {
            throw new BusinessException("文章不存在");
        }
        LikeFavorite existing = likeFavoriteMapper.selectOne(new LambdaQueryWrapper<LikeFavorite>()
                .eq(LikeFavorite::getUserId, userId)
                .eq(LikeFavorite::getArticleId, articleId)
                .eq(LikeFavorite::getType, type));
        int delta;
        if (existing != null) {
            likeFavoriteMapper.deleteById(existing.getId());
            delta = -1;
        } else {
            LikeFavorite lf = new LikeFavorite();
            lf.setUserId(userId);
            lf.setArticleId(articleId);
            lf.setType(type);
            try {
                likeFavoriteMapper.insert(lf);
            } catch (DuplicateKeyException e) {
                // 并发重复提交（连点、多标签页）：唯一索引拦下重复行，
                // 用户意图是"点赞"，此时已存在记录即为达成，按幂等成功返回，
                // 不能抛 500，也不能再加一次计数。
                log.debug("重复{}(已存在)，跳过: article={} user={}",
                        type == 1 ? "点赞" : "收藏", articleId, userId);
                return;
            }
            delta = 1;
        }
        // 原子增减计数：整行 updateById 在并发点赞/阅读时会互相覆盖计数
        String column = type == 1 ? "like_count" : "favorite_count";
        articleMapper.update(null, new LambdaUpdateWrapper<Article>()
                .eq(Article::getId, articleId)
                .setSql(column + " = GREATEST(0, COALESCE(" + column + ", 0) + " + delta + ")"));
        evictArticleCache(articleId);
    }

    public List<ArticleCategory> categoryList() {
        return categoryMapper.selectList(new LambdaQueryWrapper<ArticleCategory>()
                .eq(ArticleCategory::getStatus, 1)
                .orderByAsc(ArticleCategory::getSort));
    }

    public List<Map<String, Object>> categoryStats() {
        List<ArticleCategory> cats = categoryMapper.selectList(new LambdaQueryWrapper<ArticleCategory>()
                .eq(ArticleCategory::getStatus, 1)
                .orderByAsc(ArticleCategory::getSort));
        // 一次查询后内存聚合，替代逐分类 selectCount（N+1）；只取 category_id 一列
        Map<Long, Long> counts = new HashMap<>();
        for (Article a : articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .select(Article::getCategoryId).eq(Article::getStatus, 1))) {
            if (a.getCategoryId() != null) {
                counts.merge(a.getCategoryId(), 1L, Long::sum);
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (ArticleCategory cat : cats) {
            Map<String, Object> m = new HashMap<>();
            m.put("name", cat.getName());
            m.put("value", counts.getOrDefault(cat.getId(), 0L));
            result.add(m);
        }
        return result;
    }

    // ===== 管理端 =====

    public Page<Article> pageAdmin(long pageNum, long pageSize, Integer status, Long categoryId, String keyword) {
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<Article>()
                .eq(status != null, Article::getStatus, status)
                .eq(categoryId != null, Article::getCategoryId, categoryId)
                .like(keyword != null && !keyword.isBlank(), Article::getTitle, keyword)
                .orderByDesc(Article::getCreateTime);
        return articleMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    public void create(ArticleRequest req) {
        Article article = new Article();
        article.setTitle(req.getTitle());
        article.setSummary(req.getSummary());
        article.setContent(req.getContent());
        article.setCoverImage(req.getCoverImage());
        article.setCategoryId(req.getCategoryId());
        article.setAuthorId(UserContext.getUserId());
        article.setViewCount(0);
        article.setLikeCount(0);
        article.setFavoriteCount(0);
        article.setStatus(0);
        article.setSourceType(0);
        article.setAiLabel(0);
        articleMapper.insert(article);
        evictArticleCache(article.getId());
    }

    public void update(Long id, ArticleRequest req) {
        Article article = articleMapper.selectById(id);
        if (article == null) {
            throw new BusinessException("文章不存在");
        }
        article.setTitle(req.getTitle());
        article.setSummary(req.getSummary());
        article.setContent(req.getContent());
        article.setCoverImage(req.getCoverImage());
        article.setCategoryId(req.getCategoryId());
        articleMapper.updateById(article);
        evictArticleCache(id);
    }

    public void updateStatus(Long id, Integer status) {
        Article article = articleMapper.selectById(id);
        if (article == null) {
            throw new BusinessException("文章不存在");
        }
        article.setStatus(status);
        articleMapper.updateById(article);
        evictArticleCache(id);
    }

    /** 管理端按 ID 取文章（封面生成用） */
    public Article getById(Long id) {
        Article article = articleMapper.selectById(id);
        if (article == null) {
            throw new BusinessException("文章不存在");
        }
        return article;
    }

    public void addCategory(String name, Integer sort) {
        ArticleCategory c = new ArticleCategory();
        c.setName(name);
        c.setSort(sort == null ? 0 : sort);
        c.setStatus(1);
        categoryMapper.insert(c);
    }

    public void updateCategory(Long id, String name, Integer sort, Integer status) {
        ArticleCategory c = categoryMapper.selectById(id);
        if (c == null) {
            throw new BusinessException("分类不存在");
        }
        if (name != null) {
            c.setName(name);
        }
        if (sort != null) {
            c.setSort(sort);
        }
        if (status != null) {
            c.setStatus(status);
        }
        categoryMapper.updateById(c);
    }

    public Page<ArticleCategory> pageCategory(long pageNum, long pageSize) {
        return categoryMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<ArticleCategory>().orderByAsc(ArticleCategory::getSort));
    }

    private void evictArticleCache(Long articleId) {
        redisTemplate.delete(RedisKeys.ARTICLE + articleId);
        // 用 SCAN 迭代替代 KEYS：KEYS 是 O(N) 阻塞命令，会卡住同库的限流计数与 token 黑名单
        try (Cursor<String> cursor = redisTemplate.scan(
                ScanOptions.scanOptions().match(RedisKeys.ARTICLE_HOT + "*").count(100).build())) {
            Set<String> keys = new HashSet<>();
            cursor.forEachRemaining(keys::add);
            if (!keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception e) {
            log.warn("清理热门文章缓存失败：{}", e.getMessage());
        }
    }

    /** 批量查分类名：一次 IN 查询替代 N 次 selectById（修复列表页 N+1） */
    private Map<Long, String> categoryNames(List<Article> articles) {
        List<Long> ids = articles.stream()
                .map(Article::getCategoryId)
                .filter(id -> id != null)
                .distinct()
                .toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        // 手工 put 而非 Collectors.toMap：分类名可为 null，toMap 对 null 值抛 NPE
        Map<Long, String> map = new HashMap<>();
        for (ArticleCategory c : categoryMapper.selectList(new LambdaQueryWrapper<ArticleCategory>()
                .select(ArticleCategory::getId, ArticleCategory::getName).in(ArticleCategory::getId, ids))) {
            map.put(c.getId(), c.getName());
        }
        return map;
    }

    /** 批量查作者名：一次 IN 查询替代 N 次 selectById（修复列表页 N+1） */
    private Map<Long, String> authorNames(List<Article> articles) {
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
            map.put(u.getId(), u.getNickname() != null ? u.getNickname() : u.getUsername());
        }
        return map;
    }

    private String categoryName(Long id) {
        if (id == null) {
            return null;
        }
        ArticleCategory c = categoryMapper.selectById(id);
        return c == null ? null : c.getName();
    }

    private String authorName(Long id) {
        if (id == null) {
            return null;
        }
        User u = userMapper.selectById(id);
        return u == null ? null : (u.getNickname() != null ? u.getNickname() : u.getUsername());
    }
}
