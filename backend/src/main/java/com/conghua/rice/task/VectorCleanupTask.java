package com.conghua.rice.task;

import com.conghua.rice.client.RetrievalServiceClient;
import com.conghua.rice.common.RedisKeys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 向量库清理补偿任务。
 *
 * <p>场景：管理员下架/重建/恢复知识库文档时，MySQL 侧切片已置为失效，
 * 但检索服务（Flask + FAISS）可能因重启、超时、网络抖动而删除失败。
 * 若只打一条 warn 日志，脏向量会永久留在索引里被检索命中（内容已下架但仍可被引用），
 * 属于"数据已删、索引还在"的一致性问题。</p>
 *
 * <p>做法：删除失败的 chunkId 以 Set 形式写入 Redis 补偿队列，
 * 由本任务每 2 分钟批量重试；成功即出队，失败则留在队列等下一轮。
 * 队列为空时不做任何外部 IO，开销可忽略。</p>
 *
 * <p>注意：这里用 {@code members + srem} 而不是 {@code SPOP key count}，
 * 因为后者要 Redis 6.2+，而项目支持的最低版本（含 Windows 移植版 3.0）没有该语法。
 * 出队与删除不是原子操作，多实例并发时可能重复删除同一批 ID——检索服务的 /remove
 * 是幂等删除，重复调用无副作用。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VectorCleanupTask {

    /** 单批处理条数：兼顾吞吐与单次请求体大小 */
    private static final int BATCH_SIZE = 200;

    /** 单次调度最多处理批数，避免检索服务长期不可用时长时间占用调度线程 */
    private static final int MAX_ROUNDS = 10;

    private final StringRedisTemplate redisTemplate;
    private final RetrievalServiceClient retrievalServiceClient;

    @Scheduled(initialDelayString = "${app.vector-retry.initial-delay:60000}",
            fixedDelayString = "${app.vector-retry.interval:120000}")
    public void retryPendingRemovals() {
        try {
            int totalDone = 0;
            for (int round = 0; round < MAX_ROUNDS; round++) {
                Set<String> pending = redisTemplate.opsForSet().members(RedisKeys.KB_VECTOR_RETRY);
                if (pending == null || pending.isEmpty()) {
                    break;
                }
                if (round == 0) {
                    log.info("向量补偿队列待处理 {} 条，开始重试", pending.size());
                }

                List<String> batch = new ArrayList<>(BATCH_SIZE);
                List<Long> ids = new ArrayList<>(BATCH_SIZE);
                for (String s : pending) {
                    if (batch.size() >= BATCH_SIZE) {
                        break;
                    }
                    try {
                        ids.add(Long.valueOf(s));
                        batch.add(s);
                    } catch (NumberFormatException ignored) {
                        // 脏数据直接清掉，避免每次调度都重复扫到
                        redisTemplate.opsForSet().remove(RedisKeys.KB_VECTOR_RETRY, s);
                    }
                }
                if (ids.isEmpty()) {
                    continue;
                }
                try {
                    retrievalServiceClient.remove(ids);
                    redisTemplate.opsForSet().remove(RedisKeys.KB_VECTOR_RETRY, batch.toArray(new String[0]));
                    totalDone += ids.size();
                } catch (Exception e) {
                    // 这批留在队列里等下一轮，直接跳出避免雪崩式重试
                    log.warn("向量补偿重试失败，{} 条保留待重试：{}", ids.size(), e.toString());
                    break;
                }
            }
            if (totalDone > 0) {
                log.info("向量补偿完成，本次清理 {} 条", totalDone);
            }
        } catch (Exception e) {
            log.warn("向量补偿任务执行异常：{}", e.toString());
        }
    }
}
