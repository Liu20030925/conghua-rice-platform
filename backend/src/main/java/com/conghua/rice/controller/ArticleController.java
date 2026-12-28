package com.conghua.rice.controller;

import com.conghua.rice.common.PageResult;
import com.conghua.rice.common.Result;
import com.conghua.rice.dto.ArticleVO;
import com.conghua.rice.entity.ArticleCategory;
import com.conghua.rice.security.RequireLogin;
import com.conghua.rice.service.ArticleService;
import com.conghua.rice.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/article")
@RequiredArgsConstructor
public class ArticleController {

    private final ArticleService articleService;
    private final SearchService searchService;

    @GetMapping("/page")
    public Result<PageResult<ArticleVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                              @RequestParam(defaultValue = "10") long pageSize,
                                              @RequestParam(required = false) Long categoryId,
                                              @RequestParam(required = false) String keyword) {
        return Result.success(PageResult.of(articleService.pagePublished(pageNum, pageSize, categoryId, keyword)));
    }

    @GetMapping("/{id}")
    public Result<ArticleVO> detail(@PathVariable Long id) {
        return Result.success(articleService.detail(id));
    }

    @GetMapping("/hot/top")
    public Result<List<ArticleVO>> hot(@RequestParam(defaultValue = "10") int topN) {
        return Result.success(articleService.hot(topN));
    }

    @GetMapping("/category/list")
    public Result<List<ArticleCategory>> categories() {
        return Result.success(articleService.categoryList());
    }

    @GetMapping("/category-stats")
    public Result<List<Map<String, Object>>> categoryStats() {
        return Result.success(articleService.categoryStats());
    }

    /** 相关文章推荐：基于嵌入向量余弦相似度（语义推荐） */
    @GetMapping("/{id}/related")
    public Result<List<ArticleVO>> related(@PathVariable Long id,
                                           @RequestParam(defaultValue = "4") int limit) {
        return Result.success(searchService.related(id, Math.max(1, Math.min(limit, 8))));
    }

    @RequireLogin
    @PostMapping("/{id}/like")
    public Result<Void> like(@PathVariable Long id) {
        articleService.like(id);
        return Result.success();
    }

    @RequireLogin
    @PostMapping("/{id}/favorite")
    public Result<Void> favorite(@PathVariable Long id) {
        articleService.favorite(id);
        return Result.success();
    }
}
