package com.conghua.rice.controller.admin;

import com.conghua.rice.common.PageResult;
import com.conghua.rice.common.Result;
import com.conghua.rice.dto.UserVO;
import com.conghua.rice.security.AdminRequired;
import com.conghua.rice.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/user")
@AdminRequired
@RequiredArgsConstructor
public class AdminUserController {

    private final AuthService authService;

    @GetMapping("/page")
    public Result<PageResult<UserVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                           @RequestParam(defaultValue = "10") long pageSize,
                                           @RequestParam(required = false) String keyword) {
        return Result.success(PageResult.of(authService.pageUsers(pageNum, pageSize, keyword)));
    }

    @PutMapping("/status")
    public Result<Void> updateStatus(@RequestBody Map<String, Object> body) {
        Long userId = Long.valueOf(String.valueOf(body.get("userId")));
        Integer status = Integer.valueOf(String.valueOf(body.get("status")));
        authService.updateStatus(userId, status);
        return Result.success();
    }
}
