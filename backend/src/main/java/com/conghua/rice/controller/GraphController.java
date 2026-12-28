package com.conghua.rice.controller;

import com.conghua.rice.common.Result;
import com.conghua.rice.service.GraphService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 稻米知识图谱（公开接口）
 */
@RestController
@RequestMapping("/api/graph")
@RequiredArgsConstructor
public class GraphController {

    private final GraphService graphService;

    @GetMapping
    public Result<Map<String, Object>> graph() {
        return Result.success(graphService.graph());
    }
}
