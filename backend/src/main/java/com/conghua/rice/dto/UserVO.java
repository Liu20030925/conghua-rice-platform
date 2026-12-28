package com.conghua.rice.dto;

import com.conghua.rice.entity.User;

public record UserVO(Long id, String username, String nickname, String avatar, Integer userType, Integer points, Integer status,
                     Integer gender, Integer birthYear, String region, String identity, String bio) {

    public static UserVO from(User u) {
        if (u == null) {
            return null;
        }
        return new UserVO(u.getId(), u.getUsername(), u.getNickname(), u.getAvatar(), u.getUserType(), u.getPoints(), u.getStatus(),
                u.getGender(), u.getBirthYear(), u.getRegion(), u.getIdentity(), u.getBio());
    }
}
