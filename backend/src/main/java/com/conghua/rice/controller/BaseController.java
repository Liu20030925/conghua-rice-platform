package com.conghua.rice.controller;

import com.conghua.rice.common.Result;
import com.conghua.rice.entity.BaseLocation;
import com.conghua.rice.service.BaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/base")
@RequiredArgsConstructor
public class BaseController {

    private final BaseService baseService;

    @GetMapping("/list")
    public Result<List<BaseLocation>> list() {
        return Result.success(baseService.list());
    }
}
