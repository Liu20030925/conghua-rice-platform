package com.conghua.rice.service;

import com.conghua.rice.client.EmbeddingClient;
import com.conghua.rice.client.LlmClient;
import com.conghua.rice.client.RetrievalServiceClient;
import com.conghua.rice.common.BusinessException;
import com.conghua.rice.dto.Citation;
import com.conghua.rice.dto.QaAnswerVO;
import com.conghua.rice.dto.QaCacheEntry;
import com.conghua.rice.entity.QaRecord;
import com.conghua.rice.mapper.KbChunkMapper;
import com.conghua.rice.mapper.KbDocumentMapper;
import com.conghua.rice.mapper.QaRecordMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 问答反馈归属校验 + 缓存命中仍落记录。 */
class QaServiceCacheAndFeedbackTest {

    private QaRecordMapper qaRecordMapper;
    private KbService kbService;
    private ValueOperations<String, String> ops;
    private ObjectMapper objectMapper;
    private QaService qaService;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        qaRecordMapper = mock(QaRecordMapper.class);
        kbService = mock(KbService.class);
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        objectMapper = new ObjectMapper();

        qaService = new QaService(
                mock(EmbeddingClient.class),
                mock(RetrievalServiceClient.class),
                mock(LlmClient.class),
                mock(KbChunkMapper.class),
                mock(KbDocumentMapper.class),
                qaRecordMapper,
                mock(SensitiveWordService.class),
                kbService,
                redis,
                objectMapper);
    }

    private QaRecord recordOf(Long id, Long userId) {
        QaRecord r = new QaRecord();
        r.setId(id);
        r.setUserId(userId);
        r.setQuestion("稻瘟病怎么防");
        r.setUserFeedback(0);
        return r;
    }

    @Test
    @DisplayName("不能反馈别人的问答记录")
    void feedbackRejectsOtherUsersRecord() {
        when(qaRecordMapper.selectById(9L)).thenReturn(recordOf(9L, 2L));

        assertThatThrownBy(() -> qaService.feedback(1L, 9L, 2, "没用"))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getCode()).isEqualTo(403));

        verify(qaRecordMapper, never()).updateById(any(QaRecord.class));
    }

    @Test
    @DisplayName("本人反馈正常写入")
    void feedbackAllowsOwner() {
        when(qaRecordMapper.selectById(9L)).thenReturn(recordOf(9L, 2L));

        qaService.feedback(2L, 9L, 3, "答非所问");

        ArgumentCaptor<QaRecord> captor = ArgumentCaptor.forClass(QaRecord.class);
        verify(qaRecordMapper).updateById(captor.capture());
        assertThat(captor.getValue().getUserFeedback()).isEqualTo(3);
        assertThat(captor.getValue().getFeedbackNote()).isEqualTo("答非所问");
    }

    @Test
    @DisplayName("缓存命中也要写一条本次记录，并把 qaId 换成新记录")
    void cacheHitCreatesOwnRecord() throws Exception {
        QaAnswerVO cachedVo = new QaAnswerVO();
        cachedVo.setAnswer("早造要在清明前插完。");
        cachedVo.setCitations(List.of(new Citation(1, "水稻栽培要点", "农技站", "https://example.com/a", 1L, "片段")));
        cachedVo.setAiLabel(1);
        cachedVo.setSafetyStatus(1);
        cachedVo.setQaId(555L);

        when(kbService.currentVersion()).thenReturn("1");
        when(ops.get(anyString()))
                .thenReturn(objectMapper.writeValueAsString(new QaCacheEntry(cachedVo, "5,6")));
        when(qaRecordMapper.insert(any(QaRecord.class))).thenAnswer(inv -> {
            ((QaRecord) inv.getArgument(0)).setId(777L);
            return 1;
        });

        QaAnswerVO out = qaService.ask(7L, "早造什么时候插秧");

        assertThat(out.getAnswer()).isEqualTo("早造要在清明前插完。");
        assertThat(out.getQaId()).isEqualTo(777L);
        ArgumentCaptor<QaRecord> captor = ArgumentCaptor.forClass(QaRecord.class);
        verify(qaRecordMapper).insert(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(7L);
        assertThat(captor.getValue().getQuestion()).isEqualTo("早造什么时候插秧");
        // chunkIds 必须跟着缓存一起带出来，否则会被知识缺口看板误判成“检索未命中”
        assertThat(captor.getValue().getRetrievedChunkIds()).isEqualTo("5,6");
    }
}
