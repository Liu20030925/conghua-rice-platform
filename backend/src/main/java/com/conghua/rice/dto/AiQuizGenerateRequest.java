package com.conghua.rice.dto;

import lombok.Data;

@Data
public class AiQuizGenerateRequest {

    private String knowledgeTag;
    private Integer count;
}
