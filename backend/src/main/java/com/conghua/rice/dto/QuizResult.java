package com.conghua.rice.dto;

import lombok.Data;

import java.util.List;

@Data
public class QuizResult {

    private int totalScore;
    private int correctCount;
    private int totalCount;
    private List<Item> items;

    @Data
    public static class Item {
        private Long questionId;
        private String userAnswer;
        private String correctAnswer;
        private boolean correct;
        private String analysis;
        private int score;
    }
}
