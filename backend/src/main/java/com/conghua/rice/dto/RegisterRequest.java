package com.conghua.rice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "用户名不能为空")
        @Size(min = 3, max = 50, message = "用户名长度3-50")
        String username,

        @NotBlank(message = "密码不能为空")
        @Size(min = 8, max = 64, message = "密码长度8-64")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$", message = "密码至少8位且同时包含字母和数字")
        String password,

        String nickname,

        Integer gender,

        Integer birthYear,

        @Size(max = 50, message = "地区最长50个字符")
        String region,

        @Size(max = 20, message = "身份最长20个字符")
        String identity,

        @Size(max = 200, message = "简介最长200个字符")
        String bio) {
}
