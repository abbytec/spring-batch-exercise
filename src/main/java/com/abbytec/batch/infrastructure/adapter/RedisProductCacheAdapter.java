package com.abbytec.batch.infrastructure.adapter;

import com.abbytec.batch.application.ports.out.ProcessedProductCache;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import java.time.Duration;

@Component
@RequiredArgsConstructor
public class RedisProductCacheAdapter implements ProcessedProductCache {

    private static final String KEY_PREFIX = "processed:sku:";
    private static final Duration TTL = Duration.ofHours(24);

    private final StringRedisTemplate redisTemplate;

    @Override
    public boolean isAlreadyProcessed(String sku) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(KEY_PREFIX + sku));
    }

    @Override
    public void markAsProcessed(String sku) {
        redisTemplate.opsForValue().set(KEY_PREFIX + sku, "1", TTL);
    }
}