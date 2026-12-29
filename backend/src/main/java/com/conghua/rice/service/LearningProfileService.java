package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.conghua.rice.client.LlmClient;
import com.conghua.rice.common.RedisKeys;
import com.conghua.rice.dto.LearningProfileVO;
import com.conghua.rice.entity.KbChunk;
import com.conghua.rice.entity.Question;
import com.conghua.rice.entity.QuizRecord;
import com.conghua.rice.entity.QaRecord;
import com.conghua.rice.entity.UserPoints;
import com.conghua.rice.mapper.KbChunkMapper;
import com.conghua.rice.mapper.QaRecordMapper;
import com.conghua.rice.mapper.QuestionMapper;
import com.conghua.rice.mapper.QuizRecordMapper;
import com.conghua.rice.mapper.UserPointsMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 学习画像：按知识点聚合答题记录 → 掌握度雷达 + 薄弱点 + 大模型个性化建议
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LearningProfileService {

    private final QuizRecordMapper quizRecordMapper;
    private final QuestionMapper questionMapper;
    private final UserPointsMapper userPointsMapper;
    private final QaRecordMapper qaRecordMapper;
    private final KbChunkMapper kbChunkMapper;
    private final LlmClient llmClient;
    private final StringRedisTemplate redisTemplate;

    private static final String ADVICE_SYSTEM = "你是一个从化香米知识科普平台的学习顾问，擅长根据用户答题数据给出简洁实用的中文学习建议。";

    public LearningProfileVO profile(Long userId) {
        List<QuizRecord> records = quizRecordMapper.selectList(new LambdaQueryWrapper<QuizRecord>()
                .select(QuizRecord::getQuestionId, QuizRecord::getIsCorrect)
                .eq(QuizRecord::getUserId, userId)
                .orderByDesc(QuizRecord::getCreateTime));

        long totalAnswered = records.size();
        long totalCorrect = records.stream().filter(r -> r.getIsCorrect() != null && r.getIsCorrect() == 1).count();
        double accuracy = totalAnswered == 0 ? 0 : Math.round(totalCorrect * 1000.0 / totalAnswered) / 10.0;

        UserPoints up = userPointsMapper.selectOne(new LambdaQueryWrapper<UserPoints>()
                .eq(UserPoints::getUserId, userId));
        int points = up == null || up.getTotalPoints() == null ? 0 : up.getTotalPoints();
        long qaCount = qaRecordMapper.selectCount(new LambdaQueryWrapper<QaRecord>()
                .eq(QaRecord::getUserId, userId));

        // 按知识点（knowledge_tag）聚合
        List<LearningProfileVO.TagStat> radar = new ArrayList<>();
        List<String> weakTags = new ArrayList<>();
        if (!records.isEmpty()) {
            List<Long> questionIds = records.stream().map(QuizRecord::getQuestionId).distinct().toList();
            Map<Long, Question> questionMap = new LinkedHashMap<>();
            for (Question q : questionMapper.selectList(new LambdaQueryWrapper<Question>()
                    .select(Question::getId, Question::getKnowledgeTag).in(Question::getId, questionIds))) {
                questionMap.put(q.getId(), q);
            }
            Map<String, long[]> tagAgg = new LinkedHashMap<>();
            for (QuizRecord r : records) {
                Question q = questionMap.get(r.getQuestionId());
                String tag = q == null || q.getKnowledgeTag() == null || q.getKnowledgeTag().isBlank()
                        ? "综合知识" : q.getKnowledgeTag().trim();
                long[] agg = tagAgg.computeIfAbsent(tag, k -> new long[2]);
                agg[0]++;
                if (r.getIsCorrect() != null && r.getIsCorrect() == 1) {
                    agg[1]++;
                }
            }
            for (Map.Entry<String, long[]> e : tagAgg.entrySet()) {
                double mastery = Math.round(e.getValue()[1] * 1000.0 / e.getValue()[0]) / 10.0;
                radar.add(new LearningProfileVO.TagStat(e.getKey(), e.getValue()[0], e.getValue()[1], mastery));
            }
            radar.sort(Comparator.comparingDouble(LearningProfileVO.TagStat::mastery).reversed());
            radar.stream()
                    .filter(t -> t.mastery() < 60)
                    .limit(3)
                    .map(LearningProfileVO.TagStat::tag)
                    .forEach(weakTags::add);
        }

        return new LearningProfileVO(totalAnswered, totalCorrect, accuracy, points, qaCount,
                radar, weakTags, buildAdvice(userId, totalAnswered, accuracy, radar, weakTags),
                totalAnswered > 0);
    }

    /** 大模型生成学习建议（Redis 缓存 6 小时） */
    private String buildAdvice(Long userId, long totalAnswered, double accuracy,
                               List<LearningProfileVO.TagStat> radar, List<String> weakTags) {
        if (totalAnswered == 0) {
            return "你还没有答题记录，先去「答题闯关」来一轮测试，系统会根据你的表现生成专属学习画像。";
        }

        String cacheKey = RedisKeys.LEARNING_ADVICE + userId;
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return cached;
        }

        StringBuilder stats = new StringBuilder();
        stats.append("共答题 ").append(totalAnswered).append(" 题，正确率 ").append(accuracy).append("%。");
        stats.append("各知识点掌握情况：");
        for (LearningProfileVO.TagStat t : radar) {
            stats.append(t.tag()).append("（答 ").append(t.answered()).append(" 题，掌握度 ")
                    .append(t.mastery()).append("%）");
        }
        if (!weakTags.isEmpty()) {
            stats.append("。薄弱知识点：").append(String.join("、", weakTags));
        }

        String prompt = "用户答题数据：" + stats + "\n\n" +
                "请给出学习建议，要求：\n" +
                "1. 一句总体评价（结合正确率）。\n" +
                "2. 针对" + (weakTags.isEmpty() ? "巩固优势" : "薄弱知识点") + "给出 2~3 条具体建议，" +
                "可建议阅读平台百科对应栏目或去 AI 问答追问。\n" +
                "3. 一句鼓励语收尾。\n" +
                "总字数 150 字以内，直接输出正文，不要使用 Markdown 标题或列表序号以外的格式，用分号或换行分隔。";

        try {
            String advice = llmClient.chat(ADVICE_SYSTEM, prompt);
            if (advice != null && !advice.isBlank()) {
                // 入库关联知识库：薄弱点附一篇知识库片段标题供延伸阅读
                String extra = weakExtra(weakTags);
                advice = advice.trim() + (extra.isEmpty() ? "" : "\n\n延伸阅读：" + extra);
                redisTemplate.opsForValue().set(cacheKey, advice, Duration.ofHours(6));
                return advice;
            }
        } catch (Exception e) {
            log.warn("学习建议生成失败，降级模板: {}", e.getMessage());
        }
        return fallbackAdvice(accuracy, weakTags);
    }

    /** 薄弱知识点对应的知识库片段标题 */
    private String weakExtra(List<String> weakTags) {
        if (weakTags.isEmpty()) {
            return "";
        }
        List<KbChunk> chunks = kbChunkMapper.selectList(new LambdaQueryWrapper<KbChunk>()
                .eq(KbChunk::getIsValid, 1)
                .like(KbChunk::getContent, weakTags.get(0))
                .last("limit 1"));
        return chunks.isEmpty() ? "" : "可在「稻米百科」检索「" + weakTags.get(0) + "」了解更多";
    }

    private String fallbackAdvice(double accuracy, List<String> weakTags) {
        StringBuilder sb = new StringBuilder();
        if (accuracy >= 80) {
            sb.append("你的知识掌握相当扎实，正确率达到 ").append(accuracy).append("%。");
        } else if (accuracy >= 60) {
            sb.append("整体表现不错，正确率 ").append(accuracy).append("%，仍有提升空间。");
        } else {
            sb.append("当前正确率 ").append(accuracy).append("%，建议先从基础栏目补齐。");
        }
        if (weakTags.isEmpty()) {
            sb.append("继续保持答题节奏，尝试挑战更高难度的知识点。");
        } else {
            sb.append("建议重点复习「").append(String.join("」「", weakTags))
                    .append("」，可到稻米百科阅读对应栏目，或用 AI 问答针对性追问。");
        }
        sb.append("坚持学习，香米知识星会越来越亮！");
        return sb.toString();
    }
}
