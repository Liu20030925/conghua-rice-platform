package com.conghua.rice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LoginResponse {

    private String token;
    private UserVO user;
    /** true 表示仍在使用初始口令，前端应引导立即修改 */
    private Boolean mustChangePwd;
}
