package com.conghua.rice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_generation_log")
public class AiGenerationLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Integer type;
    private String inputParams;
    private String outputContent;
    private String modifiedContent;
    private Integer adoptStatus;
    private Integer safetyStatus;
    private String filterHitWords;
    private Long operatorId;
    private LocalDateTime createTime;
}
