package com.conghua.rice.controller;

import com.conghua.rice.common.RateLimit;
import com.conghua.rice.common.Result;
import com.conghua.rice.dto.SearchResultVO;
import com.conghua.rice.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 全站语义搜索（公开接口）
 */
@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @RateLimit(limit = 30, windowSeconds = 60, message = "搜索过于频繁，请稍后再试")
    @GetMapping
    public Result<SearchResultVO> search(@RequestParam String keyword) {
        return Result.success(searchService.search(keyword));
    }
}
