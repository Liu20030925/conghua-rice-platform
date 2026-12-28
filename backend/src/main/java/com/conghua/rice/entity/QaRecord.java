package com.conghua.rice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("qa_record")
public class QaRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String question;
    private String retrievedChunkIds;
    private String answer;
    private String citations;
    private Integer aiLabel;
    private Integer safetyStatus;
    private String filterHitWords;
    private Integer responseTime;
    private Integer userFeedback;
    private String feedbackNote;
    private LocalDateTime createTime;
}
