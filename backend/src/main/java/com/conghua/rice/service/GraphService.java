package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.conghua.rice.entity.Article;
import com.conghua.rice.entity.ArticleCategory;
import com.conghua.rice.entity.Question;
import com.conghua.rice.mapper.ArticleCategoryMapper;
import com.conghua.rice.mapper.ArticleMapper;
import com.conghua.rice.mapper.QuestionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 稻米知识图谱
 * 节点：主题中心 / 科普分类 / 知识点标签（题目聚合） / 热门文章
 * 边：中心-分类、分类-文章、知识点-文章（标题/摘要关键词命中）、知识点-中心（兜底）
 * 结果内存缓存 10 分钟，避免重复全表扫描
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GraphService {

    private final ArticleMapper articleMapper;
    private final ArticleCategoryMapper categoryMapper;
    private final QuestionMapper questionMapper;

    private static final long CACHE_TTL_MS = 10 * 60 * 1000L;
    private volatile Map<String, Object> cache;
    private volatile long cacheAt = 0L;

    private static final int MAX_ARTICLES = 14;
    private static final int MAX_TAGS = 18;

    public Map<String, Object> graph() {
        long now = System.currentTimeMillis();
        if (cache != null && now - cacheAt < CACHE_TTL_MS) {
            return cache;
        }
        Map<String, Object> result = build();
        cache = result;
        cacheAt = now;
        return result;
    }

    private Map<String, Object> build() {
        List<Map<String, Object>> nodes = new ArrayList<>();
        List<Map<String, Object>> links = new ArrayList<>();
        Set<String> linkKeys = new HashSet<>();

        // 0 主题中心
        nodes.add(node("root", "从化香米", 64, 0, "稻米知识宇宙 · 一切由此展开"));

        // 1 分类节点
        List<ArticleCategory> categories = categoryMapper.selectList(
                new LambdaQueryWrapper<ArticleCategory>()
                        .select(ArticleCategory::getId, ArticleCategory::getName)
                        .eq(ArticleCategory::getStatus, 1));
        Map<Long, String> catName = new HashMap<>();
        for (ArticleCategory c : categories) {
            catName.put(c.getId(), c.getName());
            nodes.add(node("cat-" + c.getId(), c.getName(), 40, 1, "科普分类 · 点击浏览该分类文章"));
            addLink(links, linkKeys, "root", "cat-" + c.getId());
        }

        // 2 文章节点（热门优先）
        List<Article> articles = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .select(Article::getId, Article::getTitle, Article::getSummary, Article::getContent,
                        Article::getCategoryId, Article::getViewCount)
                .eq(Article::getStatus, 1)
                .orderByDesc(Article::getViewCount)
                .last("limit " + MAX_ARTICLES));
        List<String> articleBodies = new ArrayList<>();
        for (Article a : articles) {
            String title = a.getTitle();
            String shortTitle = title != null && title.length() > 12 ? title.substring(0, 12) + "…" : title;
            Map<String, Object> n = node("art-" + a.getId(), shortTitle,
                    18 + Math.min((a.getViewCount() == null ? 0 : a.getViewCount()) / 40, 16), 3, title);
            n.put("articleId", a.getId());
            nodes.add(n);
            if (a.getCategoryId() != null && catName.containsKey(a.getCategoryId())) {
                addLink(links, linkKeys, "cat-" + a.getCategoryId(), "art-" + a.getId());
            }
            articleBodies.add((a.getTitle() == null ? "" : a.getTitle()) + " "
                    + (a.getSummary() == null ? "" : a.getSummary()) + " "
                    + (a.getContent() == null ? "" : a.getContent().replaceAll("<[^>]+>", " ")));
        }

        // 3 知识点节点（题目标签聚合，按出现次数排序）
        // 只取标签一列聚合，避免把题干/选项/答案全表拉进内存
        List<Question> questions = questionMapper.selectList(new LambdaQueryWrapper<Question>()
                .select(Question::getKnowledgeTag).eq(Question::getStatus, 1));
        Map<String, Integer> tagCount = new LinkedHashMap<>();
        for (Question q : questions) {
            String tag = q.getKnowledgeTag();
            if (tag != null && !tag.isBlank()) {
                tagCount.merge(tag.trim(), 1, Integer::sum);
            }
        }
        List<String> topTags = tagCount.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(MAX_TAGS)
                .map(Map.Entry::getKey)
                .toList();

        for (String tag : topTags) {
            int cnt = tagCount.get(tag);
            Map<String, Object> n = node("tag-" + tag, tag, 24 + Math.min(cnt * 3, 18), 2,
                    "知识点 · " + cnt + " 道相关题目，点击去闯关");
            n.put("tag", tag);
            nodes.add(n);

            // 知识点 → 文章：标题/摘要/内容关键词命中（每知识点最多连 2 篇，防止边爆炸）
            int linked = 0;
            for (int i = 0; i < articles.size() && linked < 2; i++) {
                Article a = articles.get(i);
                boolean hit = (a.getTitle() != null && a.getTitle().contains(tag))
                        || (a.getSummary() != null && a.getSummary().contains(tag))
                        || articleBodies.get(i).contains(tag);
                if (hit) {
                    addLink(links, linkKeys, "tag-" + tag, "art-" + a.getId());
                    linked++;
                }
            }
            // 无文章命中则挂到主题中心，保证图连通
            if (linked == 0) {
                addLink(links, linkKeys, "tag-" + tag, "root");
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("nodes", nodes);
        result.put("links", links);
        return result;
    }

    private Map<String, Object> node(String id, String name, int size, int category, String tip) {
        Map<String, Object> n = new HashMap<>();
        n.put("id", id);
        n.put("name", name);
        n.put("symbolSize", size);
        n.put("category", category);
        n.put("tip", tip);
        return n;
    }

    private void addLink(List<Map<String, Object>> links, Set<String> keys, String source, String target) {
        String key = source + "->" + target;
        if (source.equals(target) || keys.contains(key)) {
            return;
        }
        keys.add(key);
        Map<String, Object> l = new HashMap<>();
        l.put("source", source);
        l.put("target", target);
        links.add(l);
    }
}
