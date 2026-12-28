package com.conghua.rice.dto;

import java.util.List;

/**
 * AI 学习画像：答题掌握度雷达 + 薄弱点 + 大模型生成建议
 */
public record LearningProfileVO(
        long totalAnswered,
        long totalCorrect,
        double accuracy,
        int points,
        long qaCount,
        List<TagStat> radar,
        List<String> weakTags,
        String advice,
        boolean adviceFromAi) {

    /**
     * 单个知识点的掌握统计
     */
    public record TagStat(String tag, long answered, long correct, double mastery) {
    }
}
