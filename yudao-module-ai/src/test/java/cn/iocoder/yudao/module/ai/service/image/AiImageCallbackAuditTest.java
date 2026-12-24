package cn.iocoder.yudao.module.ai.service.image;

import cn.iocoder.yudao.module.ai.framework.ai.core.model.midjourney.api.MidjourneyApi;
import com.mzt.logapi.starter.annotation.LogRecord;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Guards the Midjourney callback against business auditing: the endpoint is {@code @PermitAll},
 * so no login user exists and an audit row could never satisfy the NOT NULL user_id column.
 * 守卫 Midjourney 回调不被业务审计：该端点是 {@code @PermitAll}，没有登录用户，
 * 审计行无法满足 user_id 非空约束。
 */
public class AiImageCallbackAuditTest {

    @Test
    public void testMidjourneyNotifyIsNotAudited() throws NoSuchMethodException {
        Method method = AiImageServiceImpl.class.getMethod("midjourneyNotify", MidjourneyApi.Notify.class);
        assertFalse(method.isAnnotationPresent(LogRecord.class),
                "Midjourney 回调是匿名机器端点，不应加 @LogRecord");
    }

}
