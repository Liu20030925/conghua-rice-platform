package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.conghua.rice.common.BusinessException;
import com.conghua.rice.common.RedisKeys;
import com.conghua.rice.dto.*;
import com.conghua.rice.entity.Question;
import com.conghua.rice.entity.QuizRecord;
import com.conghua.rice.entity.User;
import com.conghua.rice.entity.UserPoints;
import com.conghua.rice.mapper.QuestionMapper;
import com.conghua.rice.mapper.QuizRecordMapper;
import com.conghua.rice.mapper.UserMapper;
import com.conghua.rice.mapper.UserPointsMapper;
import com.conghua.rice.security.LoginUser;
import com.conghua.rice.security.UserContext;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuizService {

    private final QuestionMapper questionMapper;
    private final QuizRecordMapper quizRecordMapper;
    private final UserPointsMapper userPointsMapper;
    private final UserMapper userMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    /** 管理员是否为巡检答题：可正常作答，但不计积分、不进排行榜，统计口径也在 DashboardService 排除 */
    private boolean isAdmin() {
        LoginUser lu = UserContext.get();
        return lu != null && lu.getUserType() != null && lu.getUserType() == 1;
    }

    public List<QuizQuestionVO> random(int count) {
        // 边界收紧：防止恶意大值拉全表（int 类型已杜绝 SQL 注入，此处防滥用）
        int safeCount = Math.max(1, Math.min(count, 50));
        List<Question> questions = questionMapper.selectList(new LambdaQueryWrapper<Question>()
                .eq(Question::getStatus, 1)
                .last("order by rand() limit " + safeCount));
        return questions.stream().map(q -> QuizQuestionVO.from(q, parseOptions(q.getOptions()))).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public QuizResult submit(QuizSubmitRequest req) {
        Long userId = UserContext.getUserId();
        List<QuizSubmitRequest.Answer> answers = req.getAnswers();
        if (answers == null || answers.isEmpty()) {
            throw new BusinessException("答题内容不能为空");
        }

        QuizResult result = new QuizResult();
        int totalScore = 0;
        int correctCount = 0;
        List<QuizResult.Item> items = new ArrayList<>();

        // 批量取题：一次 IN 查询替代逐题 selectById（N+1）
        Map<Long, Question> questionMap = new HashMap<>();
        List<Long> questionIds = answers.stream().filter(java.util.Objects::nonNull).map(QuizSubmitRequest.Answer::getQuestionId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        if (!questionIds.isEmpty()) {
            for (Question q : questionMapper.selectByIds(questionIds)) {
                questionMap.put(q.getId(), q);
            }
        }
        for (QuizSubmitRequest.Answer a : answers) {
            if (a == null) {
                continue;
            }
            Question q = a.getQuestionId() == null ? null : questionMap.get(a.getQuestionId());
            if (q == null) {
                continue;
            }
            boolean correct = q.getAnswer() != null && q.getAnswer().equalsIgnoreCase(a.getAnswer());
            int score = correct ? 10 : 0;
            totalScore += score;
            if (correct) {
                correctCount++;
            }

            QuizResult.Item item = new QuizResult.Item();
            item.setQuestionId(q.getId());
            item.setUserAnswer(a.getAnswer());
            item.setCorrectAnswer(q.getAnswer());
            item.setCorrect(correct);
            item.setAnalysis(q.getAnalysis());
            item.setScore(score);
            items.add(item);

            QuizRecord record = new QuizRecord();
            record.setUserId(userId);
            record.setQuestionId(q.getId());
            record.setUserAnswer(a.getAnswer());
            record.setIsCorrect(correct ? 1 : 0);
            record.setScore(score);
            quizRecordMapper.insert(record);
        }

        result.setTotalScore(totalScore);
        result.setCorrectCount(correctCount);
        result.setTotalCount(items.size());
        result.setItems(items);

        // 管理员巡检作答：只留答题记录（供结果页/错题本验证），不落积分、不进排行榜
        if (!isAdmin()) {
            updatePoints(userId, totalScore, correctCount, items.size());
            redisTemplate.opsForZSet().incrementScore(RedisKeys.RANK_POINTS, String.valueOf(userId), totalScore);
        }

        return result;
    }

    public List<RankItem> rank() {
        Set<ZSetOperations.TypedTuple<String>> tuples =
                redisTemplate.opsForZSet().reverseRangeWithScores(RedisKeys.RANK_POINTS, 0, 49);
        if (tuples == null || tuples.isEmpty()) {
            rebuildRank();
            tuples = redisTemplate.opsForZSet().reverseRangeWithScores(RedisKeys.RANK_POINTS, 0, 49);
        }
        List<RankItem> result = new ArrayList<>();
        if (tuples != null) {
            // 批量取用户：一次 IN 查询替代逐名 selectById（最多 50 次）
            Map<Long, User> userMap = new HashMap<>();
            List<Long> rankIds = new ArrayList<>();
            for (ZSetOperations.TypedTuple<String> t : tuples) {
                try {
                    rankIds.add(Long.valueOf(t.getValue()));
                } catch (NumberFormatException ignored) {
                    // 排行榜里混入非数字成员时跳过，不让整榜 500
                }
            }
            if (!rankIds.isEmpty()) {
                for (User u : userMapper.selectBatchIds(rankIds)) {
                    userMap.put(u.getId(), u);
                }
            }
            for (ZSetOperations.TypedTuple<String> t : tuples) {
                Long userId;
                try {
                    userId = Long.valueOf(t.getValue());
                } catch (NumberFormatException ignored) {
                    continue;
                }
                User u = userMap.get(userId);
                // 管理员不参与答题排行
                if (u == null || (u.getUserType() != null && u.getUserType() == 1)) {
                    continue;
                }
                String nickname = u.getNickname() != null ? u.getNickname() : u.getUsername();
                result.add(new RankItem(userId, nickname, u.getAvatar(), t.getScore() == null ? 0 : t.getScore()));
                if (result.size() >= 20) {
                    break;
                }
            }
        }
        return result;
    }

    private void rebuildRank() {
        List<UserPoints> all = userPointsMapper.selectList(new LambdaQueryWrapper<UserPoints>()
                .select(UserPoints::getUserId, UserPoints::getTotalPoints));
        // 批量取用户类型：一次 IN 查询替代逐行 selectById
        Map<Long, User> userMap = new HashMap<>();
        List<Long> ids = all.stream().map(UserPoints::getUserId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        if (!ids.isEmpty()) {
            for (User u : userMapper.selectList(new LambdaQueryWrapper<User>()
                    .select(User::getId, User::getUserType).in(User::getId, ids))) {
                userMap.put(u.getId(), u);
            }
        }
        for (UserPoints up : all) {
            User u = up.getUserId() == null ? null : userMap.get(up.getUserId());
            // 管理员不进入排行榜
            if (u == null || (u.getUserType() != null && u.getUserType() == 1)) {
                continue;
            }
            redisTemplate.opsForZSet().add(RedisKeys.RANK_POINTS, String.valueOf(up.getUserId()),
                    up.getTotalPoints() == null ? 0 : up.getTotalPoints());
        }
    }

    private void updatePoints(Long userId, int score, int correct, int answered) {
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
    }

    private List<String> parseOptions(String options) {
        if (options == null || options.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(options, new TypeReference<List<String>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    // ===== 管理端 =====

    public IPage<QuestionVO> pageAdmin(long pageNum, long pageSize, String keyword) {
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<Question>()
                .like(keyword != null && !keyword.isBlank(), Question::getStem, keyword)
                .orderByDesc(Question::getCreateTime);
        Page<Question> page = questionMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return page.convert(q -> QuestionVO.from(q, parseOptions(q.getOptions())));
    }

    public void create(QuestionVO vo) {
        Question q = new Question();
        apply(q, vo);
        q.setSourceType(0);
        q.setStatus(1);
        questionMapper.insert(q);
    }

    public void update(QuestionVO vo) {
        Question q = questionMapper.selectById(vo.id());
        if (q == null) {
            throw new BusinessException("题目不存在");
        }
        apply(q, vo);
        questionMapper.updateById(q);
    }

    /** 停用/启用题目（停用后不再进入随机抽题） */
    public void updateStatus(Long id, Integer status) {
        Question q = questionMapper.selectById(id);
        if (q == null) {
            throw new BusinessException("题目不存在");
        }
        q.setStatus(status != null && status == 1 ? 1 : 0);
        questionMapper.updateById(q);
    }

    private void apply(Question q, QuestionVO vo) {
        q.setStem(vo.stem());
        q.setAnswer(vo.answer());
        q.setAnalysis(vo.analysis());
        q.setKnowledgeTag(vo.knowledgeTag());
        try {
            q.setOptions(objectMapper.writeValueAsString(vo.options()));
        } catch (Exception e) {
            throw new BusinessException("选项格式错误");
        }
    }
}
