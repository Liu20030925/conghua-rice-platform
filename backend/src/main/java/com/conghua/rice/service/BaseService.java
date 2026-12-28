package com.conghua.rice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.conghua.rice.common.BusinessException;
import com.conghua.rice.common.RedisKeys;
import com.conghua.rice.entity.BaseLocation;
import com.conghua.rice.mapper.BaseLocationMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BaseService {

    private final BaseLocationMapper baseLocationMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public List<BaseLocation> list() {
        String key = RedisKeys.BASE_LIST;
        String cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            try {
                return objectMapper.readValue(cached,
                        objectMapper.getTypeFactory().constructCollectionType(List.class, BaseLocation.class));
            } catch (Exception e) {
                log.warn("基地缓存反序列化失败", e);
            }
        }
        List<BaseLocation> list = baseLocationMapper.selectList(new LambdaQueryWrapper<BaseLocation>()
                .eq(BaseLocation::getStatus, 1)
                .orderByAsc(BaseLocation::getId));
        try {
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(list), Duration.ofSeconds(600));
        } catch (Exception e) {
            log.warn("基地缓存写入失败", e);
        }
        return list;
    }

    public Page<BaseLocation> pageAdmin(long pageNum, long pageSize, String keyword) {
        LambdaQueryWrapper<BaseLocation> wrapper = new LambdaQueryWrapper<BaseLocation>()
                .like(keyword != null && !keyword.isBlank(), BaseLocation::getName, keyword)
                .orderByDesc(BaseLocation::getCreateTime);
        return baseLocationMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    public void create(BaseLocation base) {
        base.setId(null);
        base.setStatus(1);
        baseLocationMapper.insert(base);
        evict();
    }

    public void update(BaseLocation base) {
        BaseLocation existing = baseLocationMapper.selectById(base.getId());
        if (existing == null) {
            throw new BusinessException("基地不存在");
        }
        baseLocationMapper.updateById(base);
        evict();
    }

    public void updateStatus(Long id, Integer status) {
        BaseLocation existing = baseLocationMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("基地不存在");
        }
        existing.setStatus(status);
        baseLocationMapper.updateById(existing);
        evict();
    }

    private void evict() {
        redisTemplate.delete(RedisKeys.BASE_LIST);
    }
}
