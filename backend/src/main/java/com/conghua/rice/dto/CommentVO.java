package com.conghua.rice.dto;

import com.conghua.rice.entity.Comment;

import java.time.LocalDateTime;

public record CommentVO(Long id, Long articleId, Long userId, String nickname, String content,
                        Integer auditStatus, LocalDateTime createTime) {

    public static CommentVO from(Comment c, String nickname) {
        return new CommentVO(c.getId(), c.getArticleId(), c.getUserId(), nickname, c.getContent(),
                c.getAuditStatus(), c.getCreateTime());
    }
}
