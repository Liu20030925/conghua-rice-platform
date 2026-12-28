package com.conghua.rice.dto;

import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(max = 50, message = "昵称最长50个字符")
        String nickname,

        @Size(max = 255, message = "头像地址过长")
        String avatar,

        Integer gender,

        Integer birthYear,

        @Size(max = 50, message = "地区最长50个字符")
        String region,

        @Size(max = 20, message = "身份最长20个字符")
        String identity,

        @Size(max = 200, message = "简介最长200个字符")
        String bio) {
}
