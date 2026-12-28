package com.conghua.rice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AiArticleGenerateRequest {

    @NotBlank(message = "主题不能为空")
    private String topic;

    private String points;
    private String length;
}
