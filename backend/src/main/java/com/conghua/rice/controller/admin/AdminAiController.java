package com.conghua.rice.controller.admin;

import com.conghua.rice.common.PageResult;
import com.conghua.rice.common.RateLimit;
import com.conghua.rice.common.Result;
import com.conghua.rice.dto.AiArticleGenerateRequest;
import com.conghua.rice.dto.AiQuizGenerateRequest;
import com.conghua.rice.entity.AiGenerationLog;
import com.conghua.rice.security.AdminRequired;
import com.conghua.rice.service.AiGenerationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/ai")
@AdminRequired
@RequiredArgsConstructor
public class AdminAiController {

    private final AiGenerationService aiGenerationService;

    @RateLimit(limit = 5, windowSeconds = 60, message = "AI 生成过于频繁，请稍后再试")
    @PostMapping("/article/generate")
    public Result<AiGenerationLog> generateArticle(@Valid @RequestBody AiArticleGenerateRequest req) {
        return Result.success(aiGenerationService.generateArticle(req));
    }

    @RateLimit(limit = 5, windowSeconds = 60, message = "AI 生成过于频繁，请稍后再试")
    @PostMapping("/quiz/generate")
    public Result<AiGenerationLog> generateQuiz(@RequestBody AiQuizGenerateRequest req) {
        return Result.success(aiGenerationService.generateQuiz(req));
    }

    @PutMapping("/log/{id}/adopt")
    public Result<Void> adopt(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        aiGenerationService.adopt(id, Integer.valueOf(String.valueOf(body.get("adoptStatus"))));
        return Result.success();
    }

    @PostMapping("/quiz/{logId}/import")
    public Result<Void> importQuiz(@PathVariable Long logId) {
        aiGenerationService.importQuiz(logId);
        return Result.success();
    }

    @PostMapping("/article/{logId}/publish")
    public Result<Void> publishArticle(@PathVariable Long logId, @RequestBody Map<String, Object> body) {
        aiGenerationService.publishArticle(logId,
                String.valueOf(body.get("title")),
                Long.valueOf(String.valueOf(body.get("categoryId"))));
        return Result.success();
    }

    @GetMapping("/log/page")
    public Result<PageResult<AiGenerationLog>> pageLog(@RequestParam(defaultValue = "1") long pageNum,
                                                       @RequestParam(defaultValue = "10") long pageSize,
                                                       @RequestParam(required = false) Integer type) {
        return Result.success(PageResult.of(aiGenerationService.pageLog(pageNum, pageSize, type)));
    }
}
