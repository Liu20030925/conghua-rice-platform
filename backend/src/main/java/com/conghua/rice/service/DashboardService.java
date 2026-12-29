package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.conghua.rice.common.RedisKeys;
import com.conghua.rice.entity.Article;
import com.conghua.rice.entity.QuizRecord;
import com.conghua.rice.mapper.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final UserMapper userMapper;
    private final ArticleMapper articleMapper;
    private final CommentMapper commentMapper;
    private final QuestionMapper questionMapper;
    private final KbDocumentMapper kbDocumentMapper;
    private final QaRecordMapper qaRecordMapper;
    private final QuizRecordMapper quizRecordMapper;
    private final StringRedisTemplate redisTemplate;

    public Map<String, Object> overview() {
        Map<String, Object> map = new HashMap<>();
        map.put("userCount", userMapper.selectCount(null));
        map.put("articleCount", articleMapper.selectCount(null));
        map.put("commentCount", commentMapper.selectCount(null));
        map.put("questionCount", questionMapper.selectCount(null));
        map.put("kbDocumentCount", kbDocumentMapper.selectCount(null));
        map.put("qaCount", qaRecordMapper.selectCount(null));
        map.put("quizCount", quizRecordMapper.selectCount(quizUserRecords()));
        map.put("quizParticipants", distinctQuizUsers());
        map.put("todayVisit", todayVisit());
        map.put("totalVisit", totalVisit());
        return map;
    }

    public List<Article> articleStats() {
        return articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .select(Article::getId, Article::getTitle, Article::getViewCount)
                .orderByDesc(Article::getViewCount)
                .last("limit 10"));
    }

    /** 普通用户的答题记录：管理员账号不参与答题闯关，其历史记录一律不计入统计 */
    private LambdaQueryWrapper<QuizRecord> quizUserRecords() {
        return new LambdaQueryWrapper<QuizRecord>()
                .notInSql(QuizRecord::getUserId, "SELECT id FROM user WHERE user_type = 1");
    }

    public Map<String, Object> quizStats() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        Long todayCount = quizRecordMapper.selectCount(quizUserRecords()
                .ge(QuizRecord::getCreateTime, todayStart));
        Map<String, Object> map = new HashMap<>();
        map.put("todayCount", todayCount);
        map.put("totalCount", quizRecordMapper.selectCount(quizUserRecords()));
        map.put("participants", distinctQuizUsers());
        return map;
    }

    public List<Map<String, Object>> visitTrend() {
        DateTimeFormatter fmt = DateTimeFormatter.ISO_DATE;
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusDays(i);
            String v = redisTemplate.opsForValue().get(RedisKeys.VISIT_COUNT + d.format(fmt));
            long count = parseLong(v);
            Map<String, Object> m = new HashMap<>();
            m.put("date", d.toString());
            m.put("count", count);
            result.add(m);
        }
        return result;
    }

    public Map<String, Object> quizAccuracy() {
        long correct = quizRecordMapper.selectCount(quizUserRecords()
                .eq(QuizRecord::getIsCorrect, 1));
        long wrong = quizRecordMapper.selectCount(quizUserRecords()
                .eq(QuizRecord::getIsCorrect, 0));
        Map<String, Object> map = new HashMap<>();
        map.put("correct", correct);
        map.put("wrong", wrong);
        return map;
    }

    private long distinctQuizUsers() {
        List<QuizRecord> records = quizRecordMapper.selectList(quizUserRecords()
                .select(QuizRecord::getUserId)
                .groupBy(QuizRecord::getUserId));
        return records.size();
    }

    private long todayVisit() {
        String key = RedisKeys.VISIT_COUNT + LocalDate.now().format(DateTimeFormatter.ISO_DATE);
        String v = redisTemplate.opsForValue().get(key);
        return parseLong(v);
    }

    private long totalVisit() {
        // 用 SCAN 代替 KEYS：KEYS 在大 key 空间下会阻塞 Redis 单线程
        long total = 0;
        try (Cursor<String> cursor = redisTemplate.scan(
                ScanOptions.scanOptions().match(RedisKeys.VISIT_COUNT + "*").count(200).build())) {
            while (cursor.hasNext()) {
                String key = cursor.next();
                total += parseLong(redisTemplate.opsForValue().get(key));
            }
        } catch (Exception e) {
            log.warn("统计累计访问量失败：{}", e.getMessage());
        }
        return total;
    }

    /** Redis 计数被外部写坏时按 0 处理，不让看板整页 500 */
    private long parseLong(String v) {
        if (v == null || v.isBlank()) {
            return 0;
        }
        try {
            return Long.parseLong(v.trim());
        } catch (NumberFormatException e) {
            log.warn("访问计数不是数字：{}", v);
            return 0;
        }
    }
}
