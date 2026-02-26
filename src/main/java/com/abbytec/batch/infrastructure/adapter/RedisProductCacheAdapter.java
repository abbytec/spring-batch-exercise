package com.abbytec.batch.infrastructure.adapter;

import com.abbytec.batch.application.ports.out.ProcessedProductCache;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.SessionCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.util.List;

@Component
@RequiredArgsConstructor
public class RedisProductCacheAdapter implements ProcessedProductCache {

    private static final String PROCESSED_PREFIX = "processed:sku:";
    private static final String LOCK_PREFIX = "processing:sku:";
    private static final Duration PROCESSED_TTL = Duration.ofHours(24);
    private static final Duration LOCK_TTL = Duration.ofMinutes(5);

    private final StringRedisTemplate redisTemplate;

    @Override
    public boolean isAlreadyProcessed(String sku) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(PROCESSED_PREFIX + sku));
    }

    @Override
    public boolean tryLock(String sku) {
        // SET NX es atómico en Redis: solo uno de N nodos concurrentes obtiene true
        return Boolean.TRUE.equals(
                redisTemplate.opsForValue().setIfAbsent(LOCK_PREFIX + sku, "1", LOCK_TTL));
    }

    @Override
    public void releaseLock(String sku) {
        redisTemplate.delete(LOCK_PREFIX + sku);
    }

    @Override
    public void markAsProcessed(String sku) {
        redisTemplate.opsForValue().set(PROCESSED_PREFIX + sku, "1", PROCESSED_TTL);
        redisTemplate.delete(LOCK_PREFIX + sku); // limpia el lock al confirmar
    }

    /**
     * Pipeline Redis usando SessionCallback: envía SET + DEL para todos los SKUs
     * en un único round-trip de red, compatible con Spring Data Redis 4.x.
     */
    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void markAllAsProcessed(List<String> skus) {
        redisTemplate.executePipelined(new SessionCallback<>() {
            @Override
            public Object execute(RedisOperations operations) {
                for (String sku : skus) {
                    operations.opsForValue().set(PROCESSED_PREFIX + sku, "1", PROCESSED_TTL);
                    operations.delete(LOCK_PREFIX + sku);
                }
                return null;
            }
        });
    }
}