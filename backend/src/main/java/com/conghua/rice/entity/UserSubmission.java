package com.conghua.rice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户投稿：审核通过后自动发布为文章并加入知识库（切片+向量，供检索/问答使用）
 */
@Data
@TableName("user_submission")
public class UserSubmission {

    /** 审核状态：0待审核，1已通过，2已驳回，3已撤回 */
    public static final int STATUS_PENDING = 0;
    public static final int STATUS_APPROVED = 1;
    public static final int STATUS_REJECTED = 2;
    public static final int STATUS_WITHDRAWN = 3;

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String title;
    private String summary;
    private String content;
    private Long categoryId;
    private Integer status;
    private String rejectReason;
    private Long articleId;
    private Long kbDocId;
    private Long reviewBy;
    private LocalDateTime reviewTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
