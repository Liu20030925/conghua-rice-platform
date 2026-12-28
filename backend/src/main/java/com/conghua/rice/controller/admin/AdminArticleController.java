package com.conghua.rice.controller.admin;

import com.conghua.rice.common.PageResult;
import com.conghua.rice.common.RateLimit;
import com.conghua.rice.common.Result;
import com.conghua.rice.dto.ArticleRequest;
import com.conghua.rice.entity.Article;
import com.conghua.rice.entity.ArticleCategory;
import com.conghua.rice.security.AdminRequired;
import com.conghua.rice.service.ArticleService;
import com.conghua.rice.service.CoverArtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/article")
@AdminRequired
@RequiredArgsConstructor
public class AdminArticleController {

    private final ArticleService articleService;
    private final CoverArtService coverArtService;

    @GetMapping("/page")
    public Result<PageResult<Article>> page(@RequestParam(defaultValue = "1") long pageNum,
                                            @RequestParam(defaultValue = "10") long pageSize,
                                            @RequestParam(required = false) Integer status,
                                            @RequestParam(required = false) Long categoryId,
                                            @RequestParam(required = false) String keyword) {
        return Result.success(PageResult.of(articleService.pageAdmin(pageNum, pageSize, status, categoryId, keyword)));
    }

    @PostMapping
    public Result<Void> create(@Valid @RequestBody ArticleRequest req) {
        articleService.create(req);
        return Result.success();
    }

    @PutMapping
    public Result<Void> update(@RequestBody Map<String, Object> body) {
        Long id = Long.valueOf(String.valueOf(body.get("id")));
        ArticleRequest req = new ArticleRequest();
        req.setTitle(String.valueOf(body.get("title")));
        req.setSummary(body.get("summary") == null ? null : String.valueOf(body.get("summary")));
        req.setContent(String.valueOf(body.get("content")));
        req.setCoverImage(body.get("coverImage") == null ? null : String.valueOf(body.get("coverImage")));
        req.setCategoryId(Long.valueOf(String.valueOf(body.get("categoryId"))));
        articleService.update(id, req);
        return Result.success();
    }

    @PutMapping("/status")
    public Result<Void> updateStatus(@RequestBody Map<String, Object> body) {
        articleService.updateStatus(Long.valueOf(String.valueOf(body.get("id"))),
                Integer.valueOf(String.valueOf(body.get("status"))));
        return Result.success();
    }

    /* ---------- 封面生成 ---------- */

    /** 智能封面（本地程序化绘制 SVG，零 token 消耗） */
    @RateLimit(limit = 20, windowSeconds = 60, message = "操作过于频繁，请稍后再试")
    @PostMapping("/{id}/cover/smart")
    public Result<Map<String, String>> smartCover(@PathVariable Long id) {
        Article a = articleService.getById(id);
        String relative = coverArtService.assignSmartCover(a);
        return Result.success(Map.of("url", "/uploads/" + relative));
    }

    /** AI 生图封面（DashScope wanx，约 0.14 元/张，限流 3 张/分钟） */
    @RateLimit(limit = 3, windowSeconds = 60, message = "AI 生图较消耗额度，每分钟最多 3 张，请稍后再试")
    @PostMapping("/{id}/cover/ai")
    public Result<Map<String, String>> aiCover(@PathVariable Long id) {
        Article a = articleService.getById(id);
        String relative = coverArtService.assignAiCover(a);
        return Result.success(Map.of("url", "/uploads/" + relative));
    }

    /** 一键为所有缺封面的文章补齐智能封面 */
    @RateLimit(limit = 3, windowSeconds = 60, message = "操作过于频繁，请稍后再试")
    @PostMapping("/cover/backfill")
    public Result<Map<String, Integer>> backfillCover() {
        return Result.success(Map.of("count", coverArtService.backfillSmart()));
    }
}
