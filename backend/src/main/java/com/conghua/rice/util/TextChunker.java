package com.conghua.rice.util;

import java.util.ArrayList;
import java.util.List;

public final class TextChunker {

    private TextChunker() {
    }

    public static List<String> chunk(String text, int maxLen, int overlap) {
        List<String> chunks = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return chunks;
        }
        String normalized = text.replaceAll("\\s+", " ").trim();
        int start = 0;
        int len = normalized.length();
        while (start < len) {
            int end = Math.min(start + maxLen, len);
            if (end < len) {
                int cut = findBoundary(normalized, end);
                end = cut > start ? cut : end;
            }
            chunks.add(normalized.substring(start, end).trim());
            if (end >= len) {
                break;
            }
            start = Math.max(end - overlap, start + 1);
        }
        return chunks;
    }

    private static int findBoundary(String text, int end) {
        int scanTo = Math.max(end - 80, 0);
        for (int i = end - 1; i > scanTo; i--) {
            char c = text.charAt(i);
            if (c == '。' || c == '.' || c == '！' || c == '!' || c == '？' || c == '?' || c == '\n' || c == '；' || c == ';') {
                return i + 1;
            }
        }
        return end;
    }
}
