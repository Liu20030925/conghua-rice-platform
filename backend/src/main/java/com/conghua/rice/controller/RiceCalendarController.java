package com.conghua.rice.controller;

import com.conghua.rice.common.Result;
import com.conghua.rice.service.RiceCalendarService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * AI 稻事日历（公开接口）
 */
@RestController
@RequestMapping("/api/rice")
@RequiredArgsConstructor
public class RiceCalendarController {

    private final RiceCalendarService riceCalendarService;

    @GetMapping("/calendar")
    public Result<Map<String, Object>> calendar() {
        return Result.success(riceCalendarService.today());
    }
}
