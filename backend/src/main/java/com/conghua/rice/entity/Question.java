package com.conghua.rice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("question")
public class Question {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String stem;
    private String options;
    private String answer;
    private String analysis;
    private String knowledgeTag;
    private Integer sourceType;
    private Integer status;
    private LocalDateTime createTime;
}
