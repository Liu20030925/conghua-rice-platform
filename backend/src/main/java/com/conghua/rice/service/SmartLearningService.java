package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.conghua.rice.client.LlmClient;
import com.conghua.rice.common.RedisKeys;
import com.conghua.rice.entity.Article;
import com.conghua.rice.entity.Question;
import com.conghua.rice.entity.QaRecord;
import com.conghua.rice.entity.QuizRecord;
import com.conghua.rice.entity.User;
import com.conghua.rice.entity.UserPoints;
import com.conghua.rice.mapper.ArticleMapper;
import com.conghua.rice.mapper.QaRecordMapper;
import com.conghua.rice.mapper.QuestionMapper;
import com.conghua.rice.mapper.QuizRecordMapper;
import com.conghua.rice.mapper.UserMapper;
import com.conghua.rice.mapper.UserPointsMapper;
import com.conghua.rice.security.LoginUser;
import com.conghua.rice.security.UserContext;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * 智能学习服务：错题本 AI 讲解 / 自适应出题 / 学习周报 / 文章划重点 / 追问链 / 兴趣词云 / 记忆闪卡
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmartLearningService {

    private final QuizRecordMapper quizRecordMapper;
    private final QuestionMapper questionMapper;
    private final QaRecordMapper qaRecordMapper;
    private final ArticleMapper articleMapper;
    private final UserPointsMapper userPointsMapper;
    private final UserMapper userMapper;
    private final LlmClient llmClient;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String TUTOR_SYSTEM =
            "你是一个从化香米知识科普平台的 AI 学习教练，讲解风格亲切清晰、紧扣香米与稻作知识，输出为简体中文。";

    // ==================== 1. 错题本 ====================

    public List<Map<String, Object>> mistakes(Long userId) {
        List<QuizRecord> wrongs = quizRecordMapper.selectList(new LambdaQueryWrapper<QuizRecord>()
                .eq(QuizRecord::getUserId, userId)
                .eq(QuizRecord::getIsCorrect, 0)
                .orderByDesc(QuizRecord::getCreateTime)
                .last("limit 60"));
        if (wrongs.isEmpty()) {
            return List.of();
        }
        Map<Long, Question> qmap = new LinkedHashMap<>();
        for (Question q : questionMapper.selectByIds(wrongs.stream().map(QuizRecord::getQuestionId).distinct().toList())) {
            qmap.put(q.getId(), q);
        }
        // 已订正（后来答对过）的题不再出现
        Set<Long> corrected = new LinkedHashSet<>();
        for (QuizRecord r : quizRecordMapper.selectList(new LambdaQueryWrapper<QuizRecord>()
                .eq(QuizRecord::getUserId, userId)
                .eq(QuizRecord::getIsCorrect, 1)
                .in(QuizRecord::getQuestionId, qmap.keySet()))) {
            corrected.add(r.getQuestionId());
        }

        Map<String, List<Map<String, Object>>> groups = new LinkedHashMap<>();
        for (QuizRecord r : wrongs) {
            Question q = qmap.get(r.getQuestionId());
            if (q == null || corrected.contains(q.getId())) {
                continue;
            }
            String tag = knowledgeTagOrDefault(q);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("questionId", q.getId());
            m.put("stem", q.getStem());
            m.put("userAnswer", r.getUserAnswer());
            m.put("correctAnswer", q.getAnswer());
            m.put("analysis", q.getAnalysis());
            m.put("time", r.getCreateTime() == null ? "" : r.getCreateTime().format(DateTimeFormatter.ofPattern("MM-dd HH:mm")));
            groups.computeIfAbsent(tag, k -> new ArrayList<>()).add(m);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        groups.forEach((tag, list) -> {
            Map<String, Object> g = new LinkedHashMap<>();
            g.put("tag", tag);
            g.put("count", list.size());
            g.put("items", list);
            result.add(g);
        });
        return result;
    }

    public Map<String, Object> mistakeExplain(Long userId, Long questionId) {
        Question q = questionMapper.selectById(questionId);
        if (q == null) {
            return Map.of("explanation", "题目不存在");
        }
        // 取该用户最近的错误答案，让讲解更有针对性
        QuizRecord last = quizRecordMapper.selectList(new LambdaQueryWrapper<QuizRecord>()
                .eq(QuizRecord::getUserId, userId)
                .eq(QuizRecord::getQuestionId, questionId)
                .eq(QuizRecord::getIsCorrect, 0)
                .orderByDesc(QuizRecord::getCreateTime)
                .last("limit 1")).stream().findFirst().orElse(null);
        String userAnswer = last == null ? "" : String.valueOf(last.getUserAnswer());

        String cacheKey = RedisKeys.SMART_MISTAKE + questionId + ":" + (userAnswer.isEmpty() ? "-" : userAnswer);
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return Map.of("explanation", cached, "fromAi", true);
        }

        String prompt = "这是一道香米知识题，用户答错了：\n题目：" + q.getStem()
                + "\n用户选择了：" + (userAnswer.isEmpty() ? "（未记录）" : userAnswer)
                + "\n正确答案是：" + q.getAnswer()
                + (q.getAnalysis() == null || q.getAnalysis().isBlank() ? "" : "\n参考解析：" + q.getAnalysis()) + "\n\n"
                + "请给出错因讲解：\n1. 一句话点出用户可能为什么选错（对错误选项的常见误解）；\n"
                + "2. 讲清楚正确答案背后的知识原理（100 字以内）；\n"
                + "3. 给一条帮助记住这个知识点的记忆技巧。\n总字数 160 字以内，直接输出正文，不要格式标记。";
        try {
            String explanation = llmClient.chat(TUTOR_SYSTEM, prompt).trim();
            redisTemplate.opsForValue().set(cacheKey, explanation, Duration.ofHours(24));
            return Map.of("explanation", explanation, "fromAi", true);
        } catch (Exception e) {
            log.warn("错题讲解生成失败，降级解析: {}", e.getMessage());
            return Map.of("explanation",
                    q.getAnalysis() == null || q.getAnalysis().isBlank()
                            ? "正确答案是 " + q.getAnswer() + "，可到「稻米百科」或「智能问答」深入了解。"
                            : q.getAnalysis(),
                    "fromAi", false);
        }
    }

    // ==================== 2. AI 自适应出题 ====================

    public Map<String, Object> adaptive(Long userId, String difficultyHint) {
        // 聚合画像：各知识点正确率 → 决定难度 + 找薄弱点
        List<QuizRecord> records = quizRecordMapper.selectList(new LambdaQueryWrapper<QuizRecord>()
                .eq(QuizRecord::getUserId, userId)
                .orderByDesc(QuizRecord::getCreateTime)
                .last("limit 200"));
        Map<String, long[]> tagAgg = new LinkedHashMap<>();
        long answered = 0, correct = 0;
        if (!records.isEmpty()) {
            Map<Long, Question> qmap = new HashMap<>();
            for (Question q : questionMapper.selectByIds(records.stream().map(QuizRecord::getQuestionId).distinct().toList())) {
                qmap.put(q.getId(), q);
            }
            for (QuizRecord r : records) {
                Question q = qmap.get(r.getQuestionId());
                if (q == null) {
                    continue;
                }
                answered++;
                String tag = knowledgeTagOrDefault(q);
                long[] agg = tagAgg.computeIfAbsent(tag, k -> new long[2]);
                agg[0]++;
                if (r.getIsCorrect() != null && r.getIsCorrect() == 1) {
                    agg[1]++;
                    correct++;
                }
            }
        }
        double accuracy = answered == 0 ? 0 : correct * 100.0 / answered;
        String difficulty = difficultyHint != null && !difficultyHint.isBlank() ? difficultyHint
                : accuracy >= 80 ? "hard" : accuracy >= 55 ? "medium" : "easy";
        List<String> weakTags = tagAgg.entrySet().stream()
                .filter(e -> e.getValue()[0] >= 2 && e.getValue()[1] * 100 / e.getValue()[0] < 60)
                .limit(3)
                .map(Map.Entry::getKey)
                .toList();
        List<String> strongTags = tagAgg.entrySet().stream()
                .filter(e -> e.getValue()[0] >= 2 && e.getValue()[1] * 100 / e.getValue()[0] >= 80)
                .limit(3)
                .map(Map.Entry::getKey)
                .toList();

        String label = "easy".equals(difficulty) ? "基础巩固" : "hard".equals(difficulty) ? "高阶挑战" : "进阶提升";
        String prompt = "请为从化香米知识科普平台出 5 道中文单选题，要求：\n"
                + "难度：" + ("easy".equals(difficulty) ? "基础常识，答对率高也要能学到知识"
                : "hard".equals(difficulty) ? "有深度，考察细节与原理，适合掌握扎实的学习者"
                : "中等难度，有适量干扰项") + "。\n"
                + (weakTags.isEmpty() ? "题目围绕从化香米的品种、种植、储藏、烹饪等知识。"
                : "重点考察薄弱知识点：" + String.join("、", weakTags)
                + (strongTags.isEmpty() ? "" : "；可穿插巩固：" + String.join("、", strongTags)) + "。") + "\n"
                + "严格输出 JSON 数组（不要 markdown 代码块），每题格式：\n"
                + "{\"stem\":\"题干\",\"options\":[\"A. ...\",\"B. ...\",\"C. ...\",\"D. ...\"],\"answer\":\"A\",\"analysis\":\"解析 50 字内\",\"knowledgeTag\":\"知识点\"}";

        List<Map<String, Object>> questions;
        try {
            questions = parseJsonArray(llmClient.chat(TUTOR_SYSTEM, prompt),
                    new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            log.warn("自适应出题生成失败: {}", e.getMessage());
            throw new com.conghua.rice.common.BusinessException("AI 出题繁忙，请稍后再试");
        }
        if (questions.size() > 5) {
            questions = questions.subList(0, 5);
        }

        String sessionId = UUID.randomUUID().toString().replace("-", "");
        try {
            redisTemplate.opsForValue().set(RedisKeys.SMART_ADAPTIVE + userId + ":" + sessionId,
                    objectMapper.writeValueAsString(questions), Duration.ofMinutes(30));
        } catch (Exception e) {
            throw new com.conghua.rice.common.BusinessException("会话保存失败，请重试");
        }

        // 返回给前端时隐去答案与解析
        List<Map<String, Object>> safe = new ArrayList<>();
        int no = 1;
        for (Map<String, Object> q : questions) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("no", no++);
            m.put("stem", q.get("stem"));
            m.put("options", q.get("options"));
            m.put("knowledgeTag", q.getOrDefault("knowledgeTag", "综合知识"));
            safe.add(m);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sessionId", sessionId);
        result.put("difficulty", difficulty);
        result.put("difficultyLabel", label);
        result.put("weakTags", weakTags);
        result.put("questions", safe);
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> adaptiveGrade(Long userId, String sessionId, List<Map<String, Object>> answers) {
        if (answers == null || answers.isEmpty()) {
            throw new com.conghua.rice.common.BusinessException("答题内容不能为空");
        }
        String cacheKey = RedisKeys.SMART_ADAPTIVE + userId + ":" + sessionId;
        String raw = redisTemplate.opsForValue().get(cacheKey);
        if (raw == null) {
            throw new com.conghua.rice.common.BusinessException("会话已过期，请重新生成题目");
        }
        List<Map<String, Object>> questions;
        try {
            questions = objectMapper.readValue(raw, new TypeReference<>() {
            });
        } catch (Exception e) {
            throw new com.conghua.rice.common.BusinessException("会话数据异常，请重新生成题目");
        }

        int totalScore = 0, correctCount = 0;
        List<Map<String, Object>> items = new ArrayList<>();
        for (Map<String, Object> a : answers) {
            if (a == null) {
                continue;
            }
            int no;
            try {
                no = Integer.parseInt(String.valueOf(a.get("no")));
            } catch (NumberFormatException e) {
                continue;
            }
            String userAnswer = String.valueOf(a.get("answer"));
            if (no < 1 || no > questions.size()) {
                continue;
            }
            Map<String, Object> q = questions.get(no - 1);
            String qAnswer = String.valueOf(q.getOrDefault("answer", ""));
            boolean isCorrect = !qAnswer.isBlank() && qAnswer.equalsIgnoreCase(userAnswer);
            int score = isCorrect ? 10 : 0;
            totalScore += score;
            if (isCorrect) {
                correctCount++;
            }

            // AI 题入库沉淀（sourceType=2 标记为自适应生成），答题记录正常入学习画像
            Long qid = persistAdaptiveQuestion(q);
            if (qid != null) {
                QuizRecord record = new QuizRecord();
                record.setUserId(userId);
                record.setQuestionId(qid);
                record.setUserAnswer(userAnswer);
                record.setIsCorrect(isCorrect ? 1 : 0);
                record.setScore(score);
                quizRecordMapper.insert(record);
            }

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("no", no);
            item.put("stem", q.get("stem"));
            item.put("userAnswer", userAnswer);
            item.put("correctAnswer", qAnswer);
            item.put("correct", isCorrect);
            item.put("analysis", q.get("analysis"));
            item.put("score", score);
            items.add(item);
        }
        redisTemplate.delete(cacheKey);

        // 管理员巡检作答：不计积分、不进排行榜
        if (!isAdminUser()) {
            awardPoints(userId, totalScore, correctCount, items.size());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalScore", totalScore);
        result.put("correctCount", correctCount);
        result.put("totalCount", items.size());
        result.put("nextDifficulty", correctCount * 10 >= items.size() * 7 ? "hard" : correctCount * 10 >= items.size() * 4 ? "medium" : "easy");
        result.put("items", items);
        return result;
    }

    private Long persistAdaptiveQuestion(Map<String, Object> q) {
        try {
            String stem = String.valueOf(q.get("stem"));
            Long exists = questionMapper.selectCount(new LambdaQueryWrapper<Question>().eq(Question::getStem, stem));
            if (exists != null && exists > 0) {
                Question q0 = questionMapper.selectOne(new LambdaQueryWrapper<Question>().eq(Question::getStem, stem).last("limit 1"));
                return q0 == null ? null : q0.getId();
            }
            Question nq = new Question();
            nq.setStem(stem);
            nq.setOptions(objectMapper.writeValueAsString(q.get("options")));
            nq.setAnswer(String.valueOf(q.get("answer")));
            nq.setAnalysis(q.get("analysis") == null ? "" : String.valueOf(q.get("analysis")));
            nq.setKnowledgeTag(q.get("knowledgeTag") == null ? "综合知识" : String.valueOf(q.get("knowledgeTag")));
            nq.setSourceType(2);
            nq.setStatus(1);
            questionMapper.insert(nq);
            return nq.getId();
        } catch (Exception e) {
            log.warn("自适应题目入库失败: {}", e.getMessage());
            return null;
        }
    }

    private boolean isAdminUser() {
        LoginUser lu = UserContext.get();
        return lu != null && lu.getUserType() != null && lu.getUserType() == 1;
    }

    private void awardPoints(Long userId, int score, int correct, int answered) {
        if (answered == 0) {
            return;
        }
        UserPoints up = userPointsMapper.selectOne(new LambdaQueryWrapper<UserPoints>()
                .eq(UserPoints::getUserId, userId));
        if (up == null) {
            up = new UserPoints();
            up.setUserId(userId);
            up.setTotalPoints(0);
            up.setTotalCorrect(0);
            up.setTotalAnswered(0);
            userPointsMapper.insert(up);
        }
        up.setTotalPoints((up.getTotalPoints() == null ? 0 : up.getTotalPoints()) + score);
        up.setTotalCorrect((up.getTotalCorrect() == null ? 0 : up.getTotalCorrect()) + correct);
        up.setTotalAnswered((up.getTotalAnswered() == null ? 0 : up.getTotalAnswered()) + answered);
        userPointsMapper.updateById(up);

        User user = userMapper.selectById(userId);
        if (user != null) {
            user.setPoints(up.getTotalPoints());
            userMapper.updateById(user);
        }
        redisTemplate.opsForZSet().incrementScore(com.conghua.rice.common.RedisKeys.RANK_POINTS,
                String.valueOf(userId), score);
    }

    // ==================== 3. AI 学习周报 ====================

    public Map<String, Object> weekly(Long userId) {
        LocalDate today = LocalDate.now();
        LocalDate monday = today.minusDays((today.getDayOfWeek().getValue() + 6) % 7L);
        String weekKey = monday.toString();
        String cacheKey = RedisKeys.SMART_WEEKLY + userId + ":" + weekKey;
        return cached(cacheKey, Duration.ofDays(7), new TypeReference<Map<String, Object>>() {
        }, () -> computeWeekly(userId, today, monday));
    }

    private Map<String, Object> computeWeekly(Long userId, LocalDate today, LocalDate monday) {
        LocalDateTime weekStart = monday.atStartOfDay();
        List<QuizRecord> weekRecords = quizRecordMapper.selectList(new LambdaQueryWrapper<QuizRecord>()
                .eq(QuizRecord::getUserId, userId)
                .ge(QuizRecord::getCreateTime, weekStart));
        long answered = weekRecords.size();
        long correct = weekRecords.stream().filter(r -> r.getIsCorrect() != null && r.getIsCorrect() == 1).count();
        double accuracy = answered == 0 ? 0 : Math.round(correct * 1000.0 / answered) / 10.0;
        long activeDays = weekRecords.stream()
                .map(r -> r.getCreateTime() == null ? "" : r.getCreateTime().toLocalDate().toString())
                .distinct().count();
        long qaCount = qaRecordMapper.selectCount(new LambdaQueryWrapper<QaRecord>()
                .eq(QaRecord::getUserId, userId)
                .ge(QaRecord::getCreateTime, weekStart));
        // 上周对比
        List<QuizRecord> prev = quizRecordMapper.selectList(new LambdaQueryWrapper<QuizRecord>()
                .eq(QuizRecord::getUserId, userId)
                .ge(QuizRecord::getCreateTime, weekStart.minusDays(7))
                .lt(QuizRecord::getCreateTime, weekStart));
        long delta = answered - prev.size();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("answered", answered);
        stats.put("accuracy", accuracy);
        stats.put("activeDays", activeDays);
        stats.put("qaCount", qaCount);
        stats.put("delta", delta);

        String report;
        boolean fromAi = false;
        if (answered == 0 && qaCount == 0) {
            report = "本周还没有学习记录。新的一周，从「答题闯关」或向稻香 AI 提一个香米问题开始吧——哪怕每天一题，掌握度也会稳步上升。";
        } else {
            String prompt = "用户本周学习数据：答题 " + answered + " 题（上周 " + prev.size() + " 题），正确率 " + accuracy
                    + "%，学习活跃 " + activeDays + " 天，向 AI 提问 " + qaCount + " 次。\n"
                    + "请写一段 150 字以内的中文学习周报：1. 一句总体评价（对比上周变化）；2. 点出一个亮点或需注意的现象；"
                    + "3. 给下周一条具体可行的学习建议。语气亲切，直接输出正文，不要格式标记。";
            try {
                report = llmClient.chat(TUTOR_SYSTEM, prompt).trim();
                fromAi = true;
            } catch (Exception e) {
                log.warn("周报生成失败，降级模板: {}", e.getMessage());
                report = "本周答题 " + answered + " 题，正确率 " + accuracy + "%，活跃 " + activeDays
                        + " 天" + (delta >= 0 ? "，比上周多答 " + delta + " 题，节奏不错" : "，比上周少了 " + (-delta) + " 题，可以加把劲")
                        + "。下周建议保持每天一题的节奏，薄弱知识点到「稻米百科」补一补。";
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("weekLabel", monday.format(DateTimeFormatter.ofPattern("M月d日")) + " - " + today.format(DateTimeFormatter.ofPattern("M月d日")));
        result.put("stats", stats);
        result.put("report", report);
        result.put("fromAi", fromAi);
        return result;
    }

    // ==================== 4. 文章 AI 划重点 ====================

    public Map<String, Object> highlight(Long articleId) {
        String cacheKey = RedisKeys.SMART_HIGHLIGHT + articleId;
        return cached(cacheKey, Duration.ofHours(24), new TypeReference<Map<String, Object>>() {
        }, () -> computeHighlight(articleId));
    }

    private Map<String, Object> computeHighlight(Long articleId) {
        Article a = articleMapper.selectById(articleId);
        if (a == null || a.getStatus() == null || a.getStatus() != 1) {
            throw new com.conghua.rice.common.BusinessException("文章不存在");
        }
        String body = a.getContent() == null ? "" : a.getContent().replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
        if (body.length() > 2200) {
            body = body.substring(0, 2200);
        }
        String prompt = "阅读这篇稻米科普文章，生成结构化划重点：\n《" + a.getTitle() + "》\n" + body + "\n\n"
                + "严格输出 JSON 对象（不要 markdown 代码块）：\n"
                + "{\"summary\":\"80 字以内的核心摘要\",\"points\":[\"3 个核心知识点，各 25 字内\"],\"followups\":[\"3 个值得继续追问的问题\"]}";
        Map<String, Object> result;
        boolean fromAi;
        try {
            JsonNode node = objectMapper.readTree(llmClient.chat(TUTOR_SYSTEM, prompt));
            result = new LinkedHashMap<>();
            result.put("summary", node.path("summary").asText(""));
            result.put("points", objectMapper.convertValue(node.path("points"), new TypeReference<List<String>>() {
            }));
            result.put("followups", objectMapper.convertValue(node.path("followups"), new TypeReference<List<String>>() {
            }));
            fromAi = true;
        } catch (Exception e) {
            log.warn("划重点生成失败，降级摘要: {}", e.getMessage());
            String summary = a.getSummary() == null || a.getSummary().isBlank() ? body.substring(0, Math.min(80, body.length())) : a.getSummary();
            result = new LinkedHashMap<>();
            result.put("summary", summary);
            result.put("points", List.of());
            result.put("followups", List.of("这篇文章讲的知识点在种植中怎么用？"));
            fromAi = false;
        }
        result.put("fromAi", fromAi);
        return result;
    }

    // ==================== 5. 问答智能追问链 ====================

    public List<String> followups(String question) {
        if (question == null || question.isBlank()) {
            return List.of();
        }
        String kw = question.trim();
        if (kw.length() > 80) {
            kw = kw.substring(0, 80);
        }
        String cacheKey = RedisKeys.SMART_FOLLOWUP + md5(kw);
        String keyword = kw;
        return cached(cacheKey, Duration.ofHours(6), new TypeReference<List<String>>() {
        }, (List<String> list) -> !list.isEmpty(), () -> computeFollowups(keyword));
    }

    private List<String> computeFollowups(String kw) {
        String prompt = "用户刚问了一个香米相关问题：「" + kw + "」\n"
                + "请生成 3 个用户顺着这个话题最可能继续追问的问题。要求：与原问题有递进关系但不重复，各 20 字以内，"
                + "严格输出 JSON 数组（不要 markdown 代码块），如 [\"问题1\",\"问题2\",\"问题3\"]。";
        List<String> list;
        try {
            list = parseJsonArray(llmClient.chat(TUTOR_SYSTEM, prompt),
                    new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.warn("追问生成失败: {}", e.getMessage());
            return List.of();
        }
        return list;
    }

    // ==================== 6. 兴趣词云 ====================

    public List<Map<String, Object>> wordcloud(Long userId) {
        Map<String, Integer> freq = new LinkedHashMap<>();
        // 答题知识点
        List<QuizRecord> records = quizRecordMapper.selectList(new LambdaQueryWrapper<QuizRecord>()
                .eq(QuizRecord::getUserId, userId).last("limit 500"));
        Set<Long> qids = new LinkedHashSet<>();
        records.forEach(r -> qids.add(r.getQuestionId()));
        if (!qids.isEmpty()) {
            for (Question q : questionMapper.selectByIds(qids)) {
                if (q.getKnowledgeTag() != null && !q.getKnowledgeTag().isBlank()) {
                    freq.merge(q.getKnowledgeTag().trim(), 2, Integer::sum);
                }
            }
        }
        // 问答记录：问题文本中出现知识点词则加权
        List<QaRecord> qas = qaRecordMapper.selectList(new LambdaQueryWrapper<QaRecord>()
                .eq(QaRecord::getUserId, userId).orderByDesc(QaRecord::getCreateTime).last("limit 60"));
        if (!freq.isEmpty()) {
            for (QaRecord qa : qas) {
                String text = qa.getQuestion() == null ? "" : qa.getQuestion();
                freq.forEach((tag, v) -> {
                    if (text.contains(tag)) {
                        freq.put(tag, v + 3);
                    }
                });
            }
        }
        // 题库全部知识标签作为兜底词（用户没碰过的给低权重，词云更丰满）
        for (Question q : questionMapper.selectList(new LambdaQueryWrapper<Question>()
                .eq(Question::getStatus, 1).last("limit 300"))) {
            if (q.getKnowledgeTag() != null && !q.getKnowledgeTag().isBlank()) {
                freq.merge(q.getKnowledgeTag().trim(), 1, Integer::sum);
            }
        }
        return freq.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(40)
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("name", e.getKey());
                    m.put("value", e.getValue());
                    return m;
                })
                .toList();
    }

    // ==================== 7. 记忆闪卡 ====================

    public List<Map<String, Object>> flashcards(Long userId) {
        // 之前标记"忘了"的卡优先重现
        Set<String> forgot = redisTemplate.opsForSet().members(RedisKeys.SMART_FLASHCARD + userId + ":forgot");
        List<Map<String, Object>> cards = new ArrayList<>();
        LinkedHashSet<Long> ids = new LinkedHashSet<>();
        if (forgot != null && !forgot.isEmpty()) {
            forgot.forEach(v -> {
                try {
                    ids.add(Long.valueOf(v));
                } catch (NumberFormatException ignored) {
                }
            });
        }
        // 错题补足
        quizRecordMapper.selectList(new LambdaQueryWrapper<QuizRecord>()
                .eq(QuizRecord::getUserId, userId)
                .eq(QuizRecord::getIsCorrect, 0)
                .orderByDesc(QuizRecord::getCreateTime).last("limit 12"))
                .forEach(r -> ids.add(r.getQuestionId()));
        // 还不够就从题库随机补
        int need = 8 - ids.size();
        if (need > 0) {
            questionMapper.selectList(new LambdaQueryWrapper<Question>()
                    .eq(Question::getStatus, 1).last("order by rand() limit " + need))
                    .forEach(q -> ids.add(q.getId()));
        }
        for (Question q : questionMapper.selectByIds(ids)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("questionId", q.getId());
            m.put("front", q.getStem());
            m.put("back", "答案：" + q.getAnswer()
                    + (q.getAnalysis() == null || q.getAnalysis().isBlank() ? "" : "\n" + q.getAnalysis()));
            m.put("tag", knowledgeTagOrDefault(q));
            m.put("forgotten", forgot != null && forgot.contains(String.valueOf(q.getId())));
            cards.add(m);
        }
        return cards;
    }

    public void reviewCard(Long userId, Long questionId, boolean remembered) {
        String forgotKey = RedisKeys.SMART_FLASHCARD + userId + ":forgot";
        if (remembered) {
            redisTemplate.opsForSet().remove(forgotKey, String.valueOf(questionId));
        } else {
            redisTemplate.opsForSet().add(forgotKey, String.valueOf(questionId));
            redisTemplate.expire(forgotKey, Duration.ofDays(14));
        }
        redisTemplate.opsForValue().set(RedisKeys.SMART_FLASHCARD + userId + ":last", dayStamp(),
                Duration.ofDays(14));
    }

    // ==================== 8. 掌握度与复习时机 ====================

    /** 记忆半衰期（天）：掌握度按 2^(-间隔/半衰期) 衰减 */
    private static final double MASTERY_HALF_LIFE_DAYS = 10.0;

    /**
     * 简单掌握度模型：正确率 × 时间衰减。
     * 输出每个知识点的掌握度、距上次作答天数、建议下次复习天数，并挑出今天该练的几条。
     */
    public Map<String, Object> mastery(Long userId) {
        List<QuizRecord> records = quizRecordMapper.selectList(new LambdaQueryWrapper<QuizRecord>()
                .eq(QuizRecord::getUserId, userId)
                .orderByDesc(QuizRecord::getCreateTime)
                .last("limit 300"));
        Map<String, Object> result = new LinkedHashMap<>();
        if (records.isEmpty()) {
            result.put("total", 0);
            result.put("dueToday", 0);
            result.put("items", List.of());
            result.put("note", "还没有答题记录，先练一轮，掌握度才有东西可算。");
            return result;
        }

        // 按题目聚合：答题次数、答对次数、最近一次作答时间
        Map<Long, int[]> agg = new LinkedHashMap<>();
        Map<Long, LocalDateTime> lastAt = new LinkedHashMap<>();
        for (QuizRecord r : records) {
            if (r.getQuestionId() == null) {
                continue;
            }
            int[] a = agg.computeIfAbsent(r.getQuestionId(), k -> new int[2]);
            a[0]++;
            if (r.getIsCorrect() != null && r.getIsCorrect() == 1) {
                a[1]++;
            }
            if (!lastAt.containsKey(r.getQuestionId())) {
                lastAt.put(r.getQuestionId(), r.getCreateTime());
            }
        }

        List<Long> ids = new ArrayList<>(agg.keySet());
        Map<Long, Question> questionMap = new LinkedHashMap<>();
        for (Question q : questionMapper.selectByIds(ids)) {
            questionMap.put(q.getId(), q);
        }

        List<Map<String, Object>> items = new ArrayList<>();
        int dueToday = 0;
        LocalDateTime now = LocalDateTime.now();
        for (Map.Entry<Long, int[]> e : agg.entrySet()) {
            Long qid = e.getKey();
            int[] a = e.getValue();
            Question q = questionMap.get(qid);
            if (q == null) {
                continue;
            }
            double accuracy = (double) a[1] / a[0];
            LocalDateTime last = lastAt.getOrDefault(qid, now);
            long days = Math.max(0, ChronoUnit.DAYS.between(last.toLocalDate(), now.toLocalDate()));
            double mastery = accuracy * Math.pow(0.5, days / MASTERY_HALF_LIFE_DAYS);
            int masteryPct = (int) Math.round(mastery * 100);

            int nextInDays;
            if (masteryPct < 60) {
                nextInDays = 0;
            } else if (masteryPct < 80) {
                nextInDays = 3;
            } else {
                nextInDays = 7;
            }
            if (nextInDays == 0) {
                dueToday++;
            }

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("questionId", qid);
            m.put("stem", q.getStem());
            m.put("tag", knowledgeTagOrDefault(q));
            m.put("attempts", a[0]);
            m.put("correct", a[1]);
            m.put("accuracy", Math.round(accuracy * 100));
            m.put("mastery", masteryPct);
            m.put("daysSinceLast", days);
            m.put("nextReviewInDays", nextInDays);
            items.add(m);
        }
        items.sort((x, y) -> (Integer) x.get("mastery") - (Integer) y.get("mastery"));

        List<Map<String, Object>> top = items.size() > 5 ? new ArrayList<>(items.subList(0, 5)) : items;
        result.put("total", items.size());
        result.put("dueToday", dueToday);
        result.put("items", top);
        result.put("model", "掌握度 = 正确率 × 2^(-距上次作答天数/10)，低于 60 分建议今天复习");
        result.put("note", dueToday > 0
                ? "今天有 " + dueToday + " 个知识点该复习了，先从下面几条开始。"
                : "今天没有到期的知识点，想练可以按最弱的来。");
        return result;
    }

    private String dayStamp() {
        return LocalDate.now().toString();
    }

    // ==================== 工具 ====================

    /**
     * JSON 缓存读穿：命中且反序列化成功直接返回（结果为 null 时亦然）；反序列化失败穿透到
     * loader 重新计算，loader 异常原样上抛且不写缓存；写缓存失败忽略。cacheIf 决定是否写缓存。
     * mistakeExplain 不走这里：其写缓存失败会触发降级解析，语义不同，故保留内联。
     */
    private <T> T cached(String cacheKey, Duration ttl, TypeReference<T> type, Supplier<T> loader) {
        return cached(cacheKey, ttl, type, result -> true, loader);
    }

    private <T> T cached(String cacheKey, Duration ttl, TypeReference<T> type,
                         Predicate<T> cacheIf, Supplier<T> loader) {
        String cachedValue = redisTemplate.opsForValue().get(cacheKey);
        if (cachedValue != null) {
            try {
                return objectMapper.readValue(cachedValue, type);
            } catch (Exception ignored) {
            }
        }
        T result = loader.get();
        if (cacheIf.test(result)) {
            try {
                redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(result), ttl);
            } catch (Exception ignored) {
            }
        }
        return result;
    }

    private String knowledgeTagOrDefault(Question q) {
        return q.getKnowledgeTag() == null || q.getKnowledgeTag().isBlank() ? "综合知识" : q.getKnowledgeTag();
    }

    private <T> T parseJsonArray(String text, TypeReference<T> type) throws Exception {
        int s = text.indexOf('[');
        int e = text.lastIndexOf(']');
        if (s < 0 || e <= s) {
            throw new IllegalStateException("AI 未返回 JSON 数组");
        }
        return objectMapper.readValue(text.substring(s, e + 1), type);
    }

    private String md5(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] bytes = md.digest(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(text.hashCode());
        }
    }
}
