package com.conghua.rice.dto;

import com.conghua.rice.entity.Article;

import java.time.LocalDateTime;

public record ArticleVO(
        Long id, String title, String summary, String content, String coverImage,
        Long categoryId, String categoryName, Long authorId, String authorName,
        Integer viewCount, Integer likeCount, Integer favoriteCount,
        Integer status, Integer sourceType, Integer aiLabel, LocalDateTime createTime) {

    public static ArticleVO from(Article a, String categoryName, String authorName) {
        if (a == null) {
            return null;
        }
        return new ArticleVO(a.getId(), a.getTitle(), a.getSummary(), a.getContent(), a.getCoverImage(),
                a.getCategoryId(), categoryName, a.getAuthorId(), authorName,
                a.getViewCount(), a.getLikeCount(), a.getFavoriteCount(),
                a.getStatus(), a.getSourceType(), a.getAiLabel(), a.getCreateTime());
    }
}
