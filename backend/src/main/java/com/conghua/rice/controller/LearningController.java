package com.conghua.rice.controller;

import com.conghua.rice.common.Result;
import com.conghua.rice.dto.LearningProfileVO;
import com.conghua.rice.security.RequireLogin;
import com.conghua.rice.security.UserContext;
import com.conghua.rice.service.LearningProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 学习画像
 */
@RestController
@RequestMapping("/api/learning")
@RequiredArgsConstructor
public class LearningController {

    private final LearningProfileService learningProfileService;

    @RequireLogin
    @GetMapping("/profile")
    public Result<LearningProfileVO> profile() {
        return Result.success(learningProfileService.profile(UserContext.getUserId()));
    }
}
