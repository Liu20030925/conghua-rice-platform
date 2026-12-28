package com.conghua.rice.dto;

/**
 * 问答引用：一条回答命中的知识库来源。
 * docId 供前端回溯到具体文档，snippet 是命中的首段原文（截断），用于“点开看依据”。
 */
public record Citation(int index, String title, String sourceUnit, String sourceUrl, Long docId, String snippet) {
}
