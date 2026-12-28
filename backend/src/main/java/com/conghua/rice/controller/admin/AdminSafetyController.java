package com.conghua.rice.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.conghua.rice.common.BusinessException;
import com.conghua.rice.common.PageResult;
import com.conghua.rice.common.Result;
import com.conghua.rice.entity.AiGenerationLog;
import com.conghua.rice.mapper.AiGenerationLogMapper;
import com.conghua.rice.security.AdminRequired;
import com.conghua.rice.service.SensitiveWordService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/admin/ai/safety")
@AdminRequired
@RequiredArgsConstructor
public class AdminSafetyController {

    private final SensitiveWordService sensitiveWordService;
    private final AiGenerationLogMapper aiGenerationLogMapper;

    @GetMapping("/keywords")
    public Result<Set<String>> keywords() {
        return Result.success(sensitiveWordService.keywords());
    }

    @PutMapping("/keywords")
    public Result<Void> updateKeywords(@RequestBody Map<String, Object> body) {
        Object keywords = body.get("keywords");
        if (!(keywords instanceof List<?> list)) {
            throw new BusinessException("keywords 必须是数组");
        }
        sensitiveWordService.updateKeywords(list.stream().map(String::valueOf).toList());
        return Result.success();
    }

    @GetMapping("/log/page")
    public Result<PageResult<AiGenerationLog>> page(@RequestParam(defaultValue = "1") long pageNum,
                                                    @RequestParam(defaultValue = "10") long pageSize,
                                                    @RequestParam(required = false) Integer safetyStatus) {
        Page<AiGenerationLog> page = aiGenerationLogMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<AiGenerationLog>()
                        .eq(safetyStatus != null, AiGenerationLog::getSafetyStatus, safetyStatus)
                        .orderByDesc(AiGenerationLog::getCreateTime));
        return Result.success(PageResult.of(page));
    }

    @PutMapping("/log/{id}/review")
    public Result<Void> review(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        AiGenerationLog log = aiGenerationLogMapper.selectById(id);
        if (log == null) {
            throw new BusinessException("记录不存在");
        }
        log.setSafetyStatus(Integer.valueOf(String.valueOf(body.get("safetyStatus"))));
        aiGenerationLogMapper.updateById(log);
        return Result.success();
    }
}
