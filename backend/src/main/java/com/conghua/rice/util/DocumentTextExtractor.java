package com.conghua.rice.util;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

public final class DocumentTextExtractor {

    private DocumentTextExtractor() {
    }

    public static String extract(String ext, byte[] bytes) throws Exception {
        String e = ext == null ? "" : ext.toLowerCase();
        return switch (e) {
            case "txt", "md" -> new String(bytes, StandardCharsets.UTF_8);
            case "pdf" -> extractPdf(bytes);
            case "docx" -> extractDocx(bytes);
            default -> throw new IllegalArgumentException("不支持的文档格式: " + ext);
        };
    }

    /**
     * 校验文件头是否与扩展名匹配（防止把 .exe / .html 改名成 .pdf 绕过白名单）。
     * txt/md 无固定魔数，退化为"前 1KB 不得含 NUL 字节"的二进制探测。
     */
    public static boolean looksLike(String ext, byte[] bytes) {
        if (bytes == null || bytes.length < 4) {
            return false;
        }
        String e = ext == null ? "" : ext.toLowerCase();
        return switch (e) {
            // %PDF
            case "pdf" -> bytes[0] == 0x25 && bytes[1] == 0x50 && bytes[2] == 0x44 && bytes[3] == 0x46;
            // PK\x03\x04（docx 本质是 zip）
            case "docx" -> bytes[0] == 0x50 && bytes[1] == 0x4B && bytes[2] == 0x03 && bytes[3] == 0x04;
            case "txt", "md" -> !containsNul(bytes);
            default -> false;
        };
    }

    private static boolean containsNul(byte[] bytes) {
        int limit = Math.min(bytes.length, 1024);
        for (int i = 0; i < limit; i++) {
            if (bytes[i] == 0x00) {
                return true;
            }
        }
        return false;
    }

    private static String extractPdf(byte[] bytes) throws Exception {
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(doc);
        }
    }

    private static String extractDocx(byte[] bytes) throws Exception {
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(bytes));
             XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
            return extractor.getText();
        }
    }
}
