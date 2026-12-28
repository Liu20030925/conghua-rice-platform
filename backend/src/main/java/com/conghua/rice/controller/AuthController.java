package com.conghua.rice.controller;

import com.conghua.rice.common.RateLimit;
import com.conghua.rice.common.Result;
import com.conghua.rice.dto.ChangePasswordRequest;
import com.conghua.rice.dto.LoginRequest;
import com.conghua.rice.dto.LoginResponse;
import com.conghua.rice.dto.RegisterRequest;
import com.conghua.rice.dto.UpdateProfileRequest;
import com.conghua.rice.dto.UserVO;
import com.conghua.rice.security.RequireLogin;
import com.conghua.rice.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @RateLimit(limit = 3, windowSeconds = 300, message = "注册过于频繁，请稍后再试")
    public Result<Void> register(@Valid @RequestBody RegisterRequest req) {
        authService.register(req);
        return Result.success();
    }

    @PostMapping("/login")
    @RateLimit(limit = 8, windowSeconds = 60, message = "登录尝试过于频繁，请稍后再试")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return Result.success(authService.login(req));
    }

    @RequireLogin
    @GetMapping("/info")
    public Result<UserVO> info() {
        return Result.success(authService.info());
    }

    @RequireLogin
    @PutMapping("/profile")
    public Result<UserVO> updateProfile(@Valid @RequestBody UpdateProfileRequest req) {
        return Result.success(authService.updateProfile(req));
    }

    @RequireLogin
    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        authService.changePassword(req);
        return Result.success();
    }

    @RequireLogin
    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        String token = null;
        if (authorization != null && authorization.startsWith("Bearer ")) {
            token = authorization.substring(7);
        }
        authService.logout(token);
        return Result.success();
    }
}
