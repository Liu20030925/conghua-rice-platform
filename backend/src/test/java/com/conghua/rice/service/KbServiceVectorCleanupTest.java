package com.conghua.rice.service;

import com.conghua.rice.client.EmbeddingClient;
import com.conghua.rice.client.RetrievalServiceClient;
import com.conghua.rice.common.RedisKeys;
import com.conghua.rice.entity.KbChunk;
import com.conghua.rice.entity.KbDocument;
import com.conghua.rice.mapper.KbChunkMapper;
import com.conghua.rice.mapper.KbDocumentMapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 下架文档时的向量清理：成功即直删，失败必须进补偿队列，
 * 否则「库里已删、索引还在」会让用户检索到已下架内容。
 */
class KbServiceVectorCleanupTest {

    private KbDocumentMapper kbDocumentMapper;
    private KbChunkMapper kbChunkMapper;
    private RetrievalServiceClient retrievalServiceClient;
    private StringRedisTemplate redisTemplate;
    private SetOperations<String, String> setOps;
    private KbService kbService;

    @BeforeAll
    static void initTableInfo() {
        // mock 单测不走 Spring 初始化，LambdaQueryWrapper 需要手动注册实体 TableInfo
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, KbChunk.class);
        TableInfoHelper.initTableInfo(assistant, KbDocument.class);
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        kbDocumentMapper = mock(KbDocumentMapper.class);
        kbChunkMapper = mock(KbChunkMapper.class);
        retrievalServiceClient = mock(RetrievalServiceClient.class);
        redisTemplate = mock(StringRedisTemplate.class);
        setOps = mock(SetOperations.class);
        ValueOperations<String, String> valueOps = mock(ValueOperations.class);

        when(redisTemplate.opsForSet()).thenReturn(setOps);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);

        kbService = new KbService(kbDocumentMapper, kbChunkMapper, mock(EmbeddingClient.class),
                retrievalServiceClient, redisTemplate);

        KbDocument doc = new KbDocument();
        doc.setId(7L);
        doc.setStatus(1);
        when(kbDocumentMapper.selectById(7L)).thenReturn(doc);
        when(kbChunkMapper.selectList(any())).thenReturn(List.of(chunk(101L), chunk(102L)));
    }

    private KbChunk chunk(Long id) {
        KbChunk c = new KbChunk();
        c.setId(id);
        c.setDocumentId(7L);
        c.setIsValid(1);
        return c;
    }

    @Test
    @DisplayName("向量删除成功时不写补偿队列")
    void noQueueWhenRemoveSucceeds() {
        kbService.deleteDocument(7L);

        verify(retrievalServiceClient).remove(anyList());
        verify(setOps, never()).add(anyString(), any(String[].class));
    }

    @Test
    @DisplayName("向量删除失败时把切片 ID 写入补偿队列")
    void enqueuesWhenRemoveFails() {
        doThrow(new RuntimeException("检索服务不可用")).when(retrievalServiceClient).remove(anyList());

        kbService.deleteDocument(7L);

        ArgumentCaptor<String[]> captor = ArgumentCaptor.forClass(String[].class);
        verify(setOps).add(eq(RedisKeys.KB_VECTOR_RETRY), captor.capture());
        assertThat(captor.getValue()).containsExactly("101", "102");
    }

    @Test
    @DisplayName("Redis 也写不进去时不影响主流程（降级为日志）")
    void deleteStillCompletesWhenRedisBroken() {
        doThrow(new RuntimeException("检索服务不可用")).when(retrievalServiceClient).remove(anyList());
        when(setOps.add(anyString(), any(String[].class))).thenThrow(new RuntimeException("redis down"));

        kbService.deleteDocument(7L);

        // 文档状态已置为下架（2），不会因为补偿队列失败而回滚
        verify(kbDocumentMapper).updateById(any(KbDocument.class));
    }
}
