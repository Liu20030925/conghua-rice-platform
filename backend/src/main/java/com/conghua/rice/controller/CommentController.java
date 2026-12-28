package com.conghua.rice.controller;

import com.conghua.rice.common.Result;
import com.conghua.rice.dto.CommentVO;
import com.conghua.rice.security.RequireLogin;
import com.conghua.rice.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/comment")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping("/{articleId}")
    public Result<List<CommentVO>> list(@PathVariable Long articleId) {
        return Result.success(commentService.listApproved(articleId));
    }

    @RequireLogin
    @PostMapping("/{articleId}")
    public Result<Void> create(@PathVariable Long articleId, @RequestBody Map<String, String> body) {
        commentService.create(articleId, body.get("content"));
        return Result.success();
    }
}
