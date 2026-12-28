package com.conghua.rice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String password;
    private String nickname;
    private String avatar;
    private Integer userType;
    private Integer status;
    private Integer points;
    /** 1=首次登录必须修改初始密码（种子账号默认 1），改密成功后置 0 */
    private Integer mustChangePwd;
    /** 0=保密 1=男 2=女 */
    private Integer gender;
    /** 出生年份，如 2003；null=未填 */
    private Integer birthYear;
    /** 所在地区，如 广东·广州 */
    private String region;
    /** 身份：学生/稻农/农技人员/消费者/其他 */
    private String identity;
    /** 一句话简介 */
    private String bio;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
