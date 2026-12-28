package com.conghua.rice.dto;

import com.conghua.rice.entity.Question;

import java.util.List;

public record QuizQuestionVO(Long id, String stem, List<String> options, String knowledgeTag) {

    public static QuizQuestionVO from(Question q, List<String> options) {
        return new QuizQuestionVO(q.getId(), q.getStem(), options, q.getKnowledgeTag());
    }
}
