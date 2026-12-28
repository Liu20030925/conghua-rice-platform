package com.conghua.rice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("share_card")
public class ShareCard {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Integer cardType;
    private Long sourceId;
    private String title;
    private String summary;
    private String sourceMeta;
    private Integer aiLabel;
    private String disclaimer;
    private String imagePath;
    private String shareToken;
    private Long createUserId;
    private Integer expireStatus;
    private LocalDateTime createTime;
}
