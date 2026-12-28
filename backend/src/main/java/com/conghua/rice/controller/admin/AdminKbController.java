package com.conghua.rice.controller.admin;

import com.conghua.rice.common.PageResult;
import com.conghua.rice.common.RateLimit;
import com.conghua.rice.common.Result;
import com.conghua.rice.entity.KbDocument;
import com.conghua.rice.security.AdminRequired;
import com.conghua.rice.service.KbService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/kb/document")
@AdminRequired
@RequiredArgsConstructor
public class AdminKbController {

    private final KbService kbService;

    @RateLimit(limit = 10, windowSeconds = 60, message = "知识库上传过于频繁，请稍后再试")
    @PostMapping("/upload")
    public Result<Void> upload(@RequestParam("file") MultipartFile file,
                               @RequestParam(required = false) String title,
                               @RequestParam(required = false) String sourceUnit,
                               @RequestParam(required = false) String sourceUrl) {
        kbService.upload(file, title, sourceUnit, sourceUrl);
        return Result.success();
    }

    @GetMapping("/page")
    public Result<PageResult<KbDocument>> page(@RequestParam(defaultValue = "1") long pageNum,
                                               @RequestParam(defaultValue = "10") long pageSize,
                                               @RequestParam(required = false) Integer status,
                                               @RequestParam(required = false) String keyword) {
        return Result.success(PageResult.of(kbService.pageAdmin(pageNum, pageSize, status, keyword)));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        kbService.deleteDocument(id);
        return Result.success();
    }

    @RateLimit(limit = 5, windowSeconds = 60, message = "重建索引过于频繁，请稍后再试")
    @PostMapping("/{id}/rebuild")
    public Result<Void> rebuild(@PathVariable Long id) {
        kbService.rebuildDocument(id);
        return Result.success();
    }

    @PostMapping("/{id}/restore")
    public Result<Void> restore(@PathVariable Long id) {
        kbService.restoreDocument(id);
        return Result.success();
    }

    @GetMapping("/{id}/chunks")
    public Result<java.util.List<com.conghua.rice.entity.KbChunk>> chunks(@PathVariable Long id) {
        return Result.success(kbService.chunksOf(id));
    }
}
