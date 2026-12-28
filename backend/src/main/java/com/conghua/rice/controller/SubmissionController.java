package com.conghua.rice.controller;

import com.conghua.rice.common.PageResult;
import com.conghua.rice.common.RateLimit;
import com.conghua.rice.common.Result;
import com.conghua.rice.dto.SubmissionRequest;
import com.conghua.rice.dto.SubmissionVO;
import com.conghua.rice.security.RequireLogin;
import com.conghua.rice.service.SubmissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 用户投稿：提交（每小时最多 5 篇）→ 我的稿件 → 撤回
 */
@RestController
@RequestMapping("/api/submission")
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissionService;

    @RequireLogin
    @RateLimit(limit = 5, windowSeconds = 3600, message = "投稿太频繁啦，每小时最多 5 篇，请稍后再试")
    @PostMapping
    public Result<Void> submit(@Valid @RequestBody SubmissionRequest req) {
        submissionService.submit(req);
        return Result.success();
    }

    @RequireLogin
    @GetMapping("/mine")
    public Result<PageResult<SubmissionVO>> mine(@RequestParam(defaultValue = "1") long pageNum,
                                                 @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(PageResult.of(submissionService.pageMine(pageNum, pageSize)));
    }

    @RequireLogin
    @PutMapping("/{id}/withdraw")
    public Result<Void> withdraw(@PathVariable Long id) {
        submissionService.withdraw(id);
        return Result.success();
    }
}
