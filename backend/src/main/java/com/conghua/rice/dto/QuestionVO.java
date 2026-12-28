package com.conghua.rice.dto;

import com.conghua.rice.entity.Question;

import java.time.LocalDateTime;
import java.util.List;

public record QuestionVO(Long id, String stem, List<String> options, String answer, String analysis,
                         String knowledgeTag, Integer sourceType, Integer status, LocalDateTime createTime) {

    public static QuestionVO from(Question q, List<String> options) {
        return new QuestionVO(q.getId(), q.getStem(), options, q.getAnswer(), q.getAnalysis(),
                q.getKnowledgeTag(), q.getSourceType(), q.getStatus(), q.getCreateTime());
    }
}
