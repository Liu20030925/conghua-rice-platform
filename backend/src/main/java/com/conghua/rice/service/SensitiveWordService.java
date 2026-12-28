package com.conghua.rice.service;

import com.conghua.rice.common.RedisKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
@RequiredArgsConstructor
public class SensitiveWordService {

    private final StringRedisTemplate redisTemplate;

    private static final List<String> DEFAULT_KEYWORDS = List.of(
            "违法", "诈骗", "赌博", "色情", "暴力", "毒品", "枪支", "谣言");

    public List<String> hitWords(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        List<String> hits = new ArrayList<>();
        String lower = text.toLowerCase();
        for (String kw : keywords()) {
            if (lower.contains(kw.toLowerCase())) {
                hits.add(kw);
            }
        }
        return hits;
    }

    public boolean contains(String text) {
        return !hitWords(text).isEmpty();
    }

    public Set<String> keywords() {
        Set<String> members = redisTemplate.opsForSet().members(RedisKeys.SAFETY_KEYWORDS);
        if (members == null || members.isEmpty()) {
            redisTemplate.opsForSet().add(RedisKeys.SAFETY_KEYWORDS, DEFAULT_KEYWORDS.toArray(new String[0]));
            return new TreeSet<>(DEFAULT_KEYWORDS);
        }
        return new TreeSet<>(members);
    }

    public void updateKeywords(List<String> keywords) {
        redisTemplate.delete(RedisKeys.SAFETY_KEYWORDS);
        if (keywords != null && !keywords.isEmpty()) {
            redisTemplate.opsForSet().add(RedisKeys.SAFETY_KEYWORDS, keywords.toArray(new String[0]));
        }
    }
}
