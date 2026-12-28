package com.conghua.rice.controller.admin;

import com.conghua.rice.common.PageResult;
import com.conghua.rice.common.Result;
import com.conghua.rice.dto.SubmissionVO;
import com.conghua.rice.security.AdminRequired;
import com.conghua.rice.service.SubmissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 投稿审核：分页查询 / 正文预览 / 通过（发布文章+加入知识库）/ 驳回
 */
@RestController
@RequestMapping("/api/admin/submission")
@AdminRequired
@RequiredArgsConstructor
public class AdminSubmissionController {

    private final SubmissionService submissionService;

    @GetMapping("/page")
    public Result<PageResult<SubmissionVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                                 @RequestParam(defaultValue = "10") long pageSize,
                                                 @RequestParam(required = false) Integer status,
                                                 @RequestParam(required = false) String keyword) {
        return Result.success(PageResult.of(submissionService.pageAdmin(pageNum, pageSize, status, keyword)));
    }

    @GetMapping("/{id}")
    public Result<SubmissionVO> detail(@PathVariable Long id) {
        return Result.success(submissionService.detail(id));
    }

    @PutMapping("/review")
    public Result<Void> review(@RequestBody Map<String, Object> body) {
        Long id = Long.valueOf(String.valueOf(body.get("id")));
        boolean approve = Boolean.parseBoolean(String.valueOf(body.get("approved")));
        Object reason = body.get("reason");
        submissionService.review(id, approve, reason == null ? null : String.valueOf(reason));
        return Result.success();
    }
}
