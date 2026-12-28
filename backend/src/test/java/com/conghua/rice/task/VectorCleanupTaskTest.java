package com.conghua.rice.task;

import com.conghua.rice.client.RetrievalServiceClient;
import com.conghua.rice.common.RedisKeys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** 向量补偿任务：空队列零开销、成功出队、失败保留待重试。 */
class VectorCleanupTaskTest {

    private SetOperations<String, String> setOps;
    private RetrievalServiceClient retrievalServiceClient;
    private VectorCleanupTask task;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        setOps = mock(SetOperations.class);
        when(redisTemplate.opsForSet()).thenReturn(setOps);
        retrievalServiceClient = mock(RetrievalServiceClient.class);
        task = new VectorCleanupTask(redisTemplate, retrievalServiceClient);
    }

    @Test
    @DisplayName("队列为空时不做任何检索服务调用")
    void noopWhenQueueEmpty() {
        when(setOps.members(RedisKeys.KB_VECTOR_RETRY)).thenReturn(Set.of());

        task.retryPendingRemovals();

        verifyNoInteractions(retrievalServiceClient);
    }

    @Test
    @DisplayName("重试成功则把已清理的 ID 移出队列")
    @SuppressWarnings("unchecked")
    void retriesAndRemovesOnSuccess() {
        when(setOps.members(RedisKeys.KB_VECTOR_RETRY))
                .thenReturn(Set.of("11", "12", "13"))
                .thenReturn(Set.of());

        task.retryPendingRemovals();

        ArgumentCaptor<List<Long>> ids = ArgumentCaptor.forClass(List.class);
        verify(retrievalServiceClient).remove(ids.capture());
        assertThat(ids.getValue()).containsExactlyInAnyOrder(11L, 12L, 13L);

        ArgumentCaptor<String[]> removed = ArgumentCaptor.forClass(String[].class);
        verify(setOps).remove(eq(RedisKeys.KB_VECTOR_RETRY), removed.capture());
        assertThat(removed.getValue()).containsExactlyInAnyOrder("11", "12", "13");
    }

    @Test
    @DisplayName("重试失败则保留队列，不误删待重试 ID")
    void keepsQueueOnFailure() {
        when(setOps.members(RedisKeys.KB_VECTOR_RETRY)).thenReturn(Set.of("21", "22"));
        doThrow(new RuntimeException("检索服务不可用"))
                .when(retrievalServiceClient).remove(any());

        task.retryPendingRemovals();

        verify(setOps, never()).remove(anyString(), any(String[].class));
    }

    @Test
    @DisplayName("队列里的非数字脏数据被直接清掉")
    void dropsGarbageEntries() {
        when(setOps.members(RedisKeys.KB_VECTOR_RETRY))
                .thenReturn(Set.of("not-a-number"))
                .thenReturn(Set.of());

        task.retryPendingRemovals();

        verify(setOps).remove(RedisKeys.KB_VECTOR_RETRY, "not-a-number");
        verifyNoInteractions(retrievalServiceClient);
    }
}
