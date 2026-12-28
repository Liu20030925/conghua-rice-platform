package com.conghua.rice.controller.admin;

import com.conghua.rice.common.PageResult;
import com.conghua.rice.common.Result;
import com.conghua.rice.dto.QuestionVO;
import com.conghua.rice.security.AdminRequired;
import com.conghua.rice.service.QuizService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/question")
@AdminRequired
@RequiredArgsConstructor
public class AdminQuestionController {

    private final QuizService quizService;

    @GetMapping("/page")
    public Result<PageResult<QuestionVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                               @RequestParam(defaultValue = "10") long pageSize,
                                               @RequestParam(required = false) String keyword) {
        return Result.success(PageResult.of(quizService.pageAdmin(pageNum, pageSize, keyword)));
    }

    @PostMapping
    public Result<Void> create(@RequestBody QuestionVO vo) {
        quizService.create(vo);
        return Result.success();
    }

    @PutMapping
    public Result<Void> update(@RequestBody QuestionVO vo) {
        quizService.update(vo);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        quizService.updateStatus(id, status);
        return Result.success();
    }
}
