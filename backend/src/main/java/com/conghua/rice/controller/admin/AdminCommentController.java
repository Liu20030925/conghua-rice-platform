package com.conghua.rice.controller.admin;

import com.conghua.rice.common.PageResult;
import com.conghua.rice.common.Result;
import com.conghua.rice.dto.CommentVO;
import com.conghua.rice.security.AdminRequired;
import com.conghua.rice.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/comment")
@AdminRequired
@RequiredArgsConstructor
public class AdminCommentController {

    private final CommentService commentService;

    @GetMapping("/page")
    public Result<PageResult<CommentVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                              @RequestParam(defaultValue = "10") long pageSize,
                                              @RequestParam(required = false) Integer auditStatus) {
        return Result.success(PageResult.of(commentService.pageAdmin(pageNum, pageSize, auditStatus)));
    }

    @PutMapping("/audit")
    public Result<Void> audit(@RequestBody Map<String, Object> body) {
        commentService.audit(Long.valueOf(String.valueOf(body.get("id"))),
                Integer.valueOf(String.valueOf(body.get("auditStatus"))));
        return Result.success();
    }
}
