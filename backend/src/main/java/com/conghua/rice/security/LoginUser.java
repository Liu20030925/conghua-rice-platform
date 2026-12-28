package com.conghua.rice.security;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LoginUser {

    private Long id;
    private Integer userType;
    private String username;
}
