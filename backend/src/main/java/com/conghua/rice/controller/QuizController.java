package com.conghua.rice.controller;

import com.conghua.rice.common.Result;
import com.conghua.rice.dto.QuizQuestionVO;
import com.conghua.rice.dto.QuizResult;
import com.conghua.rice.dto.QuizSubmitRequest;
import com.conghua.rice.dto.RankItem;
import com.conghua.rice.security.RequireLogin;
import com.conghua.rice.service.QuizService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/quiz")
@RequiredArgsConstructor
public class QuizController {

    private final QuizService quizService;

    @RequireLogin
    @GetMapping("/random")
    public Result<List<QuizQuestionVO>> random(@RequestParam(defaultValue = "10") int count) {
        return Result.success(quizService.random(count));
    }

    @RequireLogin
    @PostMapping("/submit")
    public Result<QuizResult> submit(@RequestBody QuizSubmitRequest req) {
        return Result.success(quizService.submit(req));
    }

    @RequireLogin
    @GetMapping("/rank")
    public Result<List<RankItem>> rank() {
        return Result.success(quizService.rank());
    }
}
