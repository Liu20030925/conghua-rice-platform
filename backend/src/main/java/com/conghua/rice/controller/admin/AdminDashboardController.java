package com.conghua.rice.controller.admin;

import com.conghua.rice.common.Result;
import com.conghua.rice.entity.Article;
import com.conghua.rice.security.AdminRequired;
import com.conghua.rice.service.ArticleService;
import com.conghua.rice.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/dashboard")
@AdminRequired
@RequiredArgsConstructor
public class AdminDashboardController {

    private final DashboardService dashboardService;
    private final ArticleService articleService;

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.success(dashboardService.overview());
    }

    @GetMapping("/article-stats")
    public Result<List<Article>> articleStats() {
        return Result.success(dashboardService.articleStats());
    }

    @GetMapping("/quiz-stats")
    public Result<Map<String, Object>> quizStats() {
        return Result.success(dashboardService.quizStats());
    }

    @GetMapping("/category-stats")
    public Result<List<Map<String, Object>>> categoryStats() {
        return Result.success(articleService.categoryStats());
    }

    @GetMapping("/visit-trend")
    public Result<List<Map<String, Object>>> visitTrend() {
        return Result.success(dashboardService.visitTrend());
    }

    @GetMapping("/quiz-accuracy")
    public Result<Map<String, Object>> quizAccuracy() {
        return Result.success(dashboardService.quizAccuracy());
    }
}
