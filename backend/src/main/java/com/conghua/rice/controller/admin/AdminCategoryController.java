package com.conghua.rice.controller.admin;

import com.conghua.rice.common.PageResult;
import com.conghua.rice.common.Result;
import com.conghua.rice.entity.ArticleCategory;
import com.conghua.rice.security.AdminRequired;
import com.conghua.rice.service.ArticleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/category")
@AdminRequired
@RequiredArgsConstructor
public class AdminCategoryController {

    private final ArticleService articleService;

    @GetMapping("/page")
    public Result<PageResult<ArticleCategory>> page(@RequestParam(defaultValue = "1") long pageNum,
                                                    @RequestParam(defaultValue = "50") long pageSize) {
        return Result.success(PageResult.of(articleService.pageCategory(pageNum, pageSize)));
    }

    @PostMapping
    public Result<Void> create(@RequestBody Map<String, Object> body) {
        articleService.addCategory(String.valueOf(body.get("name")),
                body.get("sort") == null ? 0 : Integer.valueOf(String.valueOf(body.get("sort"))));
        return Result.success();
    }

    @PutMapping
    public Result<Void> update(@RequestBody Map<String, Object> body) {
        articleService.updateCategory(Long.valueOf(String.valueOf(body.get("id"))),
                body.get("name") == null ? null : String.valueOf(body.get("name")),
                body.get("sort") == null ? null : Integer.valueOf(String.valueOf(body.get("sort"))),
                body.get("status") == null ? null : Integer.valueOf(String.valueOf(body.get("status"))));
        return Result.success();
    }
}
