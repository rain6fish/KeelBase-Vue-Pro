package cn.iocoder.yudao.module.mobile.util;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import jakarta.annotation.Resource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Redis-backed idempotency records for mobile writes. A key starts as an in-flight marker and is replaced by the
 * stored result, so a replay returns the original result and a concurrent duplicate is refused.
 *
 * 移动写操作的 Redis 幂等记录：键先作为处理中标记，完成后替换为结果；重放返回原结果，并发重复被拒。
 */
@Component
public class MobileIdempotencyStore {

    private static final Duration TTL = Duration.ofMinutes(10);
    private static final String PROCESSING = "__processing__";

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    public String buildKey(String scope, Long userId, String idempotencyKey) {
        Long tenantId = TenantContextHolder.getTenantId();
        return String.join(":", "mobile", "idem", scope, String.valueOf(tenantId), String.valueOf(userId), idempotencyKey);
    }

    public String get(String key) {
        return stringRedisTemplate.opsForValue().get(key);
    }

    public boolean tryBegin(String key) {
        return Boolean.TRUE.equals(stringRedisTemplate.opsForValue().setIfAbsent(key, PROCESSING, TTL));
    }

    public void store(String key, String value) {
        stringRedisTemplate.opsForValue().set(key, value, TTL);
    }

    public void delete(String key) {
        stringRedisTemplate.delete(key);
    }

    public static boolean isProcessing(String value) {
        return PROCESSING.equals(value);
    }

}
