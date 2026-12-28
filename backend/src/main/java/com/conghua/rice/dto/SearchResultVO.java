package com.conghua.rice.dto;

import java.util.List;

/**
 * 全站语义搜索结果（文章 + 知识库双通道）
 */
public record SearchResultVO(
        List<ArticleHit> articles,
        List<KnowledgeHit> knowledge,
        boolean semantic) {

    public record ArticleHit(ArticleVO article, Double score) {
    }

    public record KnowledgeHit(String title, String snippet, Double score, String sourceUnit) {
    }
}
