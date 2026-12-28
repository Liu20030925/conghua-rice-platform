package com.conghua.rice.controller;

import com.conghua.rice.common.BusinessException;
import com.conghua.rice.common.PageResult;
import com.conghua.rice.common.RateLimit;
import com.conghua.rice.common.Result;
import com.conghua.rice.dto.QaAnswerVO;
import com.conghua.rice.entity.QaRecord;
import com.conghua.rice.security.RequireLogin;
import com.conghua.rice.security.UserContext;
import com.conghua.rice.service.QaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/qa")
@RequiredArgsConstructor
public class QaController {

    private final QaService qaService;

    @RequireLogin
    @RateLimit(limit = 12, windowSeconds = 60, message = "提问太快了，歇一分钟再来问稻香")
    @PostMapping("/ask")
    public Result<QaAnswerVO> ask(@RequestBody Map<String, String> body) {
        return Result.success(qaService.ask(UserContext.getUserId(), body.get("question")));
    }

    @RequireLogin
    @GetMapping("/history")
    public Result<PageResult<QaRecord>> history(@RequestParam(defaultValue = "1") long pageNum,
                                                @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(PageResult.of(qaService.history(UserContext.getUserId(), pageNum, pageSize)));
    }

    @RequireLogin
    @PostMapping("/feedback")
    public Result<Void> feedback(@RequestBody Map<String, Object> body) {
        Object rawQaId = body.get("qaId");
        Object rawFeedback = body.get("feedback");
        if (rawQaId == null || rawFeedback == null) {
            throw new BusinessException("反馈参数不完整");
        }
        long qaId;
        int feedback;
        try {
            qaId = Long.parseLong(String.valueOf(rawQaId));
            feedback = Integer.parseInt(String.valueOf(rawFeedback));
        } catch (NumberFormatException e) {
            throw new BusinessException("反馈参数不合法");
        }
        qaService.feedback(UserContext.getUserId(), qaId, feedback,
                body.get("note") == null ? null : String.valueOf(body.get("note")));
        return Result.success();
    }
}
