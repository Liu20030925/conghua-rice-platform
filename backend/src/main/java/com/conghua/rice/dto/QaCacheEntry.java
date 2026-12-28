package com.conghua.rice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 问答缓存载体：除答案本身，还要带上命中片段 ID，
 * 这样缓存命中后重新落记录时 chunkIds 不为空，不会把正常问答误判成“检索未命中”。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QaCacheEntry {

    private QaAnswerVO vo;
    private String chunkIds;
}
