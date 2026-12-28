package com.conghua.rice.service;

import com.conghua.rice.client.EmbeddingClient;
import com.conghua.rice.client.LlmClient;
import com.conghua.rice.client.RetrievalServiceClient;
import com.conghua.rice.entity.QaRecord;
import com.conghua.rice.mapper.KbChunkMapper;
import com.conghua.rice.mapper.KbDocumentMapper;
import com.conghua.rice.mapper.QaRecordMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** 知识缺口聚合：归一合并、计数、建议动作、健康记录不计入。 */
class QaServiceKnowledgeGapsTest {

    private QaRecordMapper qaRecordMapper;
    private KbChunkMapper kbChunkMapper;
    private QaService qaService;

    @BeforeEach
    void setUp() {
        qaRecordMapper = mock(QaRecordMapper.class);
        kbChunkMapper = mock(KbChunkMapper.class);
        qaService = new QaService(
                mock(EmbeddingClient.class),
                mock(RetrievalServiceClient.class),
                mock(LlmClient.class),
                kbChunkMapper,
                mock(KbDocumentMapper.class),
                qaRecordMapper,
                mock(SensitiveWordService.class),
                mock(KbService.class),
                mock(StringRedisTemplate.class),
                new ObjectMapper());
    }

    private QaRecord record(String question, int feedback, String chunkIds, String answer, int minutesAgo) {
        QaRecord r = new QaRecord();
        r.setQuestion(question);
        r.setUserFeedback(feedback);
        r.setRetrievedChunkIds(chunkIds);
        r.setAnswer(answer);
        r.setCreateTime(LocalDateTime.now().minusMinutes(minutesAgo));
        return r;
    }

    @Test
    @DisplayName("同一问题的不同标点归一为一组，次数与负反馈/空命中分别累计")
    void groupsNormalizedQuestionsAndCounts() {
        when(qaRecordMapper.selectList(any())).thenReturn(List.of(
                record("香米怎么煮？", 2, "1,2", "先把水烧开……", 10),
                record("香米怎么煮", 3, "", "未检索到相关信息。", 5),
                record("香米怎么储存", 0, "", "未检索到相关信息。", 8)));

        Map<String, Object> result = qaService.knowledgeGaps();

        assertThat(result.get("sampleSize")).isEqualTo(3);
        assertThat(result.get("negativeCount")).isEqualTo(2);
        assertThat(result.get("emptyHitCount")).isEqualTo(2);
        assertThat(result.get("gapCount")).isEqualTo(2);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> gaps = (List<Map<String, Object>>) result.get("gaps");
        Map<String, Object> merged = gaps.stream()
                .filter(g -> "香米怎么煮？".equals(g.get("question")))
                .findFirst()
                .orElseThrow();
        assertThat(merged.get("count")).isEqualTo(2);
        assertThat(merged.get("negative")).isEqualTo(2);
        assertThat(merged.get("emptyHit")).isEqualTo(1);
        // emptyHit(1) < negative(2) → 判为「答非所问」
        assertThat(merged.get("advice")).isEqualTo("答非所问 · 补片段或重写答案");
        // 次数相同按插入顺序稳定，最近一次应取较早插入链中第一条命中的时间
        assertThat(merged.get("sample").toString()).contains("先把水烧开");

        Map<String, Object> emptyOnly = gaps.stream()
                .filter(g -> "香米怎么储存".equals(g.get("question")))
                .findFirst()
                .orElseThrow();
        assertThat(emptyOnly.get("advice")).isEqualTo("检索未命中 · 补一篇知识库文档");
    }

    @Test
    @DisplayName("正常问答（有命中、无负反馈）不进缺口清单，且不触发任何额外查询")
    void healthyRecordsProduceNoGaps() {
        when(qaRecordMapper.selectList(any())).thenReturn(List.of(
                record("早造稻和晚造稻有什么区别？", 0, "11,12", "早造生长期较短……", 3)));

        Map<String, Object> result = qaService.knowledgeGaps();

        assertThat(result.get("gapCount")).isEqualTo(0);
        assertThat(result.get("emptyHitCount")).isEqualTo(0);
        assertThat(result.get("negativeCount")).isEqualTo(0);
        verifyNoInteractions(kbChunkMapper);
    }

    @Test
    @DisplayName("空白问题被跳过，不影响统计口径")
    void blankQuestionIsIgnored() {
        when(qaRecordMapper.selectList(any())).thenReturn(List.of(
                record("   ", 2, "", "", 1),
                record("米怎么存", 2, "", "", 2)));

        Map<String, Object> result = qaService.knowledgeGaps();

        assertThat(result.get("gapCount")).isEqualTo(1);
    }
}
