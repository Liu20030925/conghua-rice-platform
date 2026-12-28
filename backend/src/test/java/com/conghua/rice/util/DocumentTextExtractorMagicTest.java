package com.conghua.rice.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/** 文件魔数校验：扩展名白名单之外再加一层内容校验，防止改名绕过。 */
class DocumentTextExtractorMagicTest {

    private static final byte[] PDF = "%PDF-1.7\n...".getBytes(StandardCharsets.UTF_8);

    @Test
    @DisplayName("PDF 头匹配才放行")
    void pdfMagic() {
        assertThat(DocumentTextExtractor.looksLike("pdf", PDF)).isTrue();
        // 伪装成 pdf 的纯文本
        assertThat(DocumentTextExtractor.looksLike("pdf", "hello world".getBytes(StandardCharsets.UTF_8)))
                .isFalse();
    }

    @Test
    @DisplayName("docx 必须是 zip 容器（PK\\03\\04）")
    void docxMagic() {
        byte[] zip = {0x50, 0x4B, 0x03, 0x04, 0x14, 0x00};
        assertThat(DocumentTextExtractor.looksLike("docx", zip)).isTrue();
        assertThat(DocumentTextExtractor.looksLike("docx", PDF)).isFalse();
    }

    @Test
    @DisplayName("txt/md 无魔数，用 NUL 字节判二进制")
    void textMagic() {
        assertThat(DocumentTextExtractor.looksLike("txt", "从化香米".getBytes(StandardCharsets.UTF_8))).isTrue();
        assertThat(DocumentTextExtractor.looksLike("md", "# 标题".getBytes(StandardCharsets.UTF_8))).isTrue();
        byte[] binary = {0x4D, 0x5A, 0x00, 0x01, 0x02, 0x03};
        assertThat(DocumentTextExtractor.looksLike("txt", binary)).isFalse();
    }

    @Test
    @DisplayName("过短或未知扩展名一律拒绝")
    void rejectsShortAndUnknown() {
        assertThat(DocumentTextExtractor.looksLike("pdf", new byte[]{0x25})).isFalse();
        assertThat(DocumentTextExtractor.looksLike("exe", PDF)).isFalse();
        assertThat(DocumentTextExtractor.looksLike(null, PDF)).isFalse();
        assertThat(DocumentTextExtractor.looksLike("pdf", null)).isFalse();
    }
}
