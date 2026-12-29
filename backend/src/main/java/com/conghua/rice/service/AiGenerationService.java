package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.conghua.rice.client.LlmClient;
import com.conghua.rice.common.BusinessException;
import com.conghua.rice.common.Prompts;
import com.conghua.rice.dto.AiArticleGenerateRequest;
import com.conghua.rice.dto.AiQuizGenerateRequest;
import com.conghua.rice.entity.AiGenerationLog;
import com.conghua.rice.entity.Article;
import com.conghua.rice.entity.Question;
import com.conghua.rice.mapper.AiGenerationLogMapper;
import com.conghua.rice.mapper.ArticleMapper;
import com.conghua.rice.mapper.QuestionMapper;
import com.conghua.rice.security.UserContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AiGenerationService {

    private final LlmClient llmClient;
    private final SensitiveWordService sensitiveWordService;
    private final AiGenerationLogMapper aiGenerationLogMapper;
    private final QuestionMapper questionMapper;
    private final ArticleMapper articleMapper;
    private final ObjectMapper objectMapper;

    public AiGenerationLog generateArticle(AiArticleGenerateRequest req) {
        String content = llmClient.chat(Prompts.RAG_SYSTEM, Prompts.articleGenerate(req.getTopic(), req.getPoints(), req.getLength()));
        return saveLog(1, req, content);
    }

    public AiGenerationLog generateQuiz(AiQuizGenerateRequest req) {
        int count = req.getCount() == null ? 5 : req.getCount();
        String content = llmClient.chat(Prompts.RAG_SYSTEM, Prompts.quizGenerate(req.getKnowledgeTag(), count));
        return saveLog(2, req, content);
    }

    private AiGenerationLog saveLog(int type, Object req, String output) {
        List<String> hitWords = sensitiveWordService.hitWords(output);
        AiGenerationLog log = new AiGenerationLog();
        log.setType(type);
        try {
            log.setInputParams(objectMapper.writeValueAsString(req));
        } catch (Exception ignored) {
            log.setInputParams("{}");
        }
        log.setOutputContent(output);
        log.setAdoptStatus(0);
        log.setSafetyStatus(hitWords.isEmpty() ? 1 : 2);
        log.setFilterHitWords(hitWords.isEmpty() ? null : String.join(",", hitWords));
        log.setOperatorId(UserContext.getUserId());
        aiGenerationLogMapper.insert(log);
        return log;
    }

    public void adopt(Long logId, Integer adoptStatus) {
        AiGenerationLog log = aiGenerationLogMapper.selectById(logId);
        if (log == null) {
            throw new BusinessException("记录不存在");
        }
        log.setAdoptStatus(adoptStatus);
        aiGenerationLogMapper.updateById(log);
    }

    @Transactional(rollbackFor = Exception.class)
    public void importQuiz(Long logId) {
        AiGenerationLog log = aiGenerationLogMapper.selectById(logId);
        if (log == null) {
            throw new BusinessException("记录不存在");
        }
        String json = log.getModifiedContent() != null && !log.getModifiedContent().isBlank()
                ? log.getModifiedContent() : log.getOutputContent();
        try {
            JsonNode array = objectMapper.readTree(extractJsonArray(json));
            if (array == null || !array.isArray()) {
                throw new BusinessException("未解析到有效题目");
            }
            int count = 0;
            for (JsonNode node : array) {
                Question q = new Question();
                q.setStem(node.path("stem").asText());
                q.setOptions(node.path("options").toString());
                q.setAnswer(node.path("answer").asText());
                q.setAnalysis(node.path("analysis").asText());
                q.setKnowledgeTag(node.path("knowledge_tag").asText());
                q.setSourceType(1);
                q.setStatus(1);
                questionMapper.insert(q);
                count++;
            }
            log.setAdoptStatus(1);
            aiGenerationLogMapper.updateById(log);
            if (count == 0) {
                throw new BusinessException("未解析到有效题目");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("题目解析失败，请检查AI输出格式");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void publishArticle(Long logId, String title, Long categoryId) {
        AiGenerationLog log = aiGenerationLogMapper.selectById(logId);
        if (log == null) {
            throw new BusinessException("记录不存在");
        }
        String content = log.getModifiedContent() != null && !log.getModifiedContent().isBlank()
                ? log.getModifiedContent() : log.getOutputContent();

        if (content == null || content.isBlank()) {
            throw new BusinessException("生成内容为空，无法发布");
        }
        Article article = new Article();
        article.setTitle(title);
        article.setSummary(content.length() > 100 ? content.substring(0, 100) : content);
        article.setContent(content);
        article.setCategoryId(categoryId);
        article.setAuthorId(UserContext.getUserId());
        article.setViewCount(0);
        article.setLikeCount(0);
        article.setFavoriteCount(0);
        article.setStatus(0);
        article.setSourceType(1);
        article.setAiLabel(1);
        articleMapper.insert(article);

        log.setAdoptStatus(1);
        aiGenerationLogMapper.updateById(log);
    }

    public Page<AiGenerationLog> pageLog(long pageNum, long pageSize, Integer type) {
        return aiGenerationLogMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<AiGenerationLog>()
                        .eq(type != null, AiGenerationLog::getType, type)
                        .orderByDesc(AiGenerationLog::getCreateTime));
    }

    private String extractJsonArray(String text) {
        if (text == null || text.isBlank()) {
            throw new BusinessException("AI输出不含JSON数组");
        }
        int start = text.indexOf('[');
        int end = text.lastIndexOf(']');
        if (start < 0 || end <= start) {
            throw new BusinessException("AI输出不含JSON数组");
        }
        return text.substring(start, end + 1);
    }
}
