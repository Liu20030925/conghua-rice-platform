package com.conghua.rice.controller.admin;

import com.conghua.rice.common.PageResult;
import com.conghua.rice.common.Result;
import com.conghua.rice.entity.BaseLocation;
import com.conghua.rice.security.AdminRequired;
import com.conghua.rice.service.BaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/base")
@AdminRequired
@RequiredArgsConstructor
public class AdminBaseController {

    private final BaseService baseService;

    @GetMapping("/page")
    public Result<PageResult<BaseLocation>> page(@RequestParam(defaultValue = "1") long pageNum,
                                                 @RequestParam(defaultValue = "10") long pageSize,
                                                 @RequestParam(required = false) String keyword) {
        return Result.success(PageResult.of(baseService.pageAdmin(pageNum, pageSize, keyword)));
    }

    @PostMapping
    public Result<Void> create(@RequestBody BaseLocation base) {
        baseService.create(base);
        return Result.success();
    }

    @PutMapping
    public Result<Void> update(@RequestBody BaseLocation base) {
        baseService.update(base);
        return Result.success();
    }

    @PutMapping("/status")
    public Result<Void> updateStatus(@RequestBody Map<String, Object> body) {
        baseService.updateStatus(Long.valueOf(String.valueOf(body.get("id"))),
                Integer.valueOf(String.valueOf(body.get("status"))));
        return Result.success();
    }
}
