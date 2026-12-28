package com.conghua.rice.controller.admin;

import com.conghua.rice.common.Result;
import com.conghua.rice.entity.QaRecord;
import com.conghua.rice.security.AdminRequired;
import com.conghua.rice.service.QaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/qa/feedback")
@AdminRequired
@RequiredArgsConstructor
public class AdminQaFeedbackController {

    private final QaService qaService;

    @GetMapping("/stats")
    public Result<List<QaRecord>> stats() {
        return Result.success(qaService.negativeFeedbackStats());
    }

    /** 知识缺口：负反馈 + 检索为空的提问聚类，按次数排序，附建议动作 */
    @GetMapping("/gaps")
    public Result<Map<String, Object>> gaps() {
        return Result.success(qaService.knowledgeGaps());
    }
}
