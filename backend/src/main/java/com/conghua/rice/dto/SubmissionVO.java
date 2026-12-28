package com.conghua.rice.dto;

import com.conghua.rice.entity.UserSubmission;

import java.time.LocalDateTime;

/**
 * 投稿 VO：带分类名与投稿人昵称，正文按需返回（列表不带，详情/预览带）
 */
public record SubmissionVO(
        Long id, Long userId, String username, String title, String summary,
        Long categoryId, String categoryName, Integer status, String rejectReason,
        Long articleId, Long kbDocId, LocalDateTime reviewTime, LocalDateTime createTime,
        String content) {

    public static SubmissionVO from(UserSubmission s, String username, String categoryName, boolean withContent) {
        if (s == null) {
            return null;
        }
        return new SubmissionVO(s.getId(), s.getUserId(), username, s.getTitle(), s.getSummary(),
                s.getCategoryId(), categoryName, s.getStatus(), s.getRejectReason(),
                s.getArticleId(), s.getKbDocId(), s.getReviewTime(), s.getCreateTime(),
                withContent ? s.getContent() : null);
    }
}
