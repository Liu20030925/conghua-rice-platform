package com.conghua.rice.controller;

import com.conghua.rice.common.RateLimit;
import com.conghua.rice.common.Result;
import com.conghua.rice.security.RequireLogin;
import com.conghua.rice.security.UserContext;
import com.conghua.rice.service.SmartLearningService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 智能学习：错题本 / 自适应出题 / 学习周报 / 划重点 / 追问链 / 词云 / 闪卡
 */
@RestController
@RequestMapping("/api/smart")
@RateLimit(limit = 40, windowSeconds = 60, message = "智能学习接口请求过密，稍等一分钟")
@RequiredArgsConstructor
public class SmartLearningController {

    private final SmartLearningService smartLearningService;

    // ===== 错题本 =====
    @RequireLogin
    @GetMapping("/mistakes")
    public Result<List<Map<String, Object>>> mistakes() {
        return Result.success(smartLearningService.mistakes(UserContext.getUserId()));
    }

    @RequireLogin
    @GetMapping("/mistakes/explain/{questionId}")
    public Result<Map<String, Object>> mistakeExplain(@PathVariable Long questionId) {
        return Result.success(smartLearningService.mistakeExplain(UserContext.getUserId(), questionId));
    }

    // ===== AI 自适应出题 =====
    @RequireLogin
    @GetMapping("/adaptive")
    public Result<Map<String, Object>> adaptive(@RequestParam(required = false) String difficulty) {
        return Result.success(smartLearningService.adaptive(UserContext.getUserId(), difficulty));
    }

    @RequireLogin
    @PostMapping("/adaptive/grade")
    public Result<Map<String, Object>> adaptiveGrade(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> answers = (List<Map<String, Object>>) body.get("answers");
        return Result.success(smartLearningService.adaptiveGrade(UserContext.getUserId(),
                String.valueOf(body.get("sessionId")), answers));
    }

    // ===== AI 学习周报 =====
    @RequireLogin
    @GetMapping("/weekly")
    public Result<Map<String, Object>> weekly() {
        return Result.success(smartLearningService.weekly(UserContext.getUserId()));
    }

    // ===== 文章 AI 划重点（公开） =====
    @GetMapping("/article/{id}/highlight")
    public Result<Map<String, Object>> highlight(@PathVariable Long id) {
        return Result.success(smartLearningService.highlight(id));
    }

    // ===== 问答追问链 =====
    @RequireLogin
    @GetMapping("/qa/followups")
    public Result<List<String>> followups(@RequestParam String question) {
        return Result.success(smartLearningService.followups(question));
    }

    // ===== 兴趣词云 =====
    @RequireLogin
    @GetMapping("/wordcloud")
    public Result<List<Map<String, Object>>> wordcloud() {
        return Result.success(smartLearningService.wordcloud(UserContext.getUserId()));
    }

    // ===== 记忆闪卡 =====
    @RequireLogin
    @GetMapping("/flashcards")
    public Result<List<Map<String, Object>>> flashcards() {
        return Result.success(smartLearningService.flashcards(UserContext.getUserId()));
    }

    @RequireLogin
    @PostMapping("/flashcards/review")
    public Result<Void> reviewCard(@RequestBody Map<String, Object> body) {
        smartLearningService.reviewCard(UserContext.getUserId(),
                Long.valueOf(String.valueOf(body.get("questionId"))),
                Boolean.parseBoolean(String.valueOf(body.get("remembered"))));
        return Result.success();
    }

    // ===== 掌握度与复习时机 =====
    @RequireLogin
    @GetMapping("/mastery")
    public Result<Map<String, Object>> mastery() {
        return Result.success(smartLearningService.mastery(UserContext.getUserId()));
    }
}
