package cn.iocoder.yudao.module.mobile.util;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import jakarta.annotation.Resource;
import lombok.Data;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.IDEMPOTENCY_KEY_INVALID;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.IDEMPOTENCY_KEY_MISSING;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.IDEMPOTENCY_KEY_REUSED;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.IDEMPOTENCY_REQUEST_IN_PROGRESS;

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
    private static final Pattern KEY_PATTERN = Pattern.compile("[A-Za-z0-9._-]{1,128}");

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    public String requireKey(String idempotencyKey) {
        if (StrUtil.isEmpty(idempotencyKey)) {
            throw exception(IDEMPOTENCY_KEY_MISSING);
        }
        if (!KEY_PATTERN.matcher(idempotencyKey).matches()) {
            throw exception(IDEMPOTENCY_KEY_INVALID);
        }
        return idempotencyKey;
    }

    public <T> T execute(String scope, Long userId, String idempotencyKey, String fingerprint,
                         Class<T> responseType, Supplier<T> action) {
        String key = buildKey(scope, userId, idempotencyKey);
        String stored = get(key);
        if (stored != null) {
            return replay(stored, fingerprint, responseType);
        }
        if (!tryBegin(key)) {
            stored = get(key);
            if (stored != null) {
                return replay(stored, fingerprint, responseType);
            }
            throw exception(IDEMPOTENCY_REQUEST_IN_PROGRESS);
        }
        try {
            T response = action.get();
            store(key, JsonUtils.toJsonString(new IdempotencyRecord(fingerprint, JsonUtils.toJsonString(response))));
            return response;
        } catch (RuntimeException ex) {
            delete(key);
            throw ex;
        }
    }

    private <T> T replay(String stored, String fingerprint, Class<T> responseType) {
        if (isProcessing(stored)) {
            throw exception(IDEMPOTENCY_REQUEST_IN_PROGRESS);
        }
        IdempotencyRecord record = JsonUtils.parseObject(stored, IdempotencyRecord.class);
        if (record == null || !fingerprint.equals(record.getFingerprint())) {
            throw exception(IDEMPOTENCY_KEY_REUSED);
        }
        return JsonUtils.parseObject(record.getResponseJson(), responseType);
    }

    private String buildKey(String scope, Long userId, String idempotencyKey) {
        Long tenantId = TenantContextHolder.getTenantId();
        return String.join(":", "mobile", "idem", scope, String.valueOf(tenantId), String.valueOf(userId), idempotencyKey);
    }

    private String get(String key) {
        return stringRedisTemplate.opsForValue().get(key);
    }

    private boolean tryBegin(String key) {
        return Boolean.TRUE.equals(stringRedisTemplate.opsForValue().setIfAbsent(key, PROCESSING, TTL));
    }

    private void store(String key, String value) {
        stringRedisTemplate.opsForValue().set(key, value, TTL);
    }

    private void delete(String key) {
        stringRedisTemplate.delete(key);
    }

    private static boolean isProcessing(String value) {
        return PROCESSING.equals(value);
    }

    @Data
    public static class IdempotencyRecord {

        private String fingerprint;
        private String responseJson;

        public IdempotencyRecord() {
        }

        public IdempotencyRecord(String fingerprint, String responseJson) {
            this.fingerprint = fingerprint;
            this.responseJson = responseJson;
        }

    }

}
