package com.conghua.rice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SubmissionRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 120, message = "标题不能超过 120 字")
    private String title;

    @Size(max = 300, message = "摘要不能超过 300 字")
    private String summary;

    @NotBlank(message = "正文不能为空")
    @Size(max = 20000, message = "正文不能超过 20000 字")
    private String content;

    @NotNull(message = "分类不能为空")
    private Long categoryId;
}
