package com.conghua.rice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("kb_document")
public class KbDocument {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String sourceUnit;
    private String sourceUrl;
    private String filePath;
    private Long uploaderId;
    private Integer chunkCount;
    private Integer status;
    private LocalDate publishDate;
    private LocalDate collectDate;
    private String usageScope;
    private Integer auditStatus;
    private Long auditorId;
    private LocalDateTime auditTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
