// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.iocoder.yudao.framework.common.biz.system.logger.OperateLogCommonApi;
import cn.iocoder.yudao.framework.common.biz.system.logger.dto.OperateLogCreateReqDTO;
import cn.iocoder.yudao.framework.common.biz.system.oauth2.OAuth2TokenCommonApi;
import cn.iocoder.yudao.framework.common.biz.system.oauth2.dto.OAuth2AccessTokenCheckRespDTO;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.quartz.config.YudaoAsyncAutoConfiguration;
import cn.iocoder.yudao.framework.security.config.SecurityProperties;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The audit row an approved AI write produces must land under the caller's tenant.
 *
 * <p>An AI tool write is held, then executed on a request that carries the bearer token but no
 * {@code tenant-id} header. The generated module's own table is not tenant-scoped, so nothing used to
 * establish a tenant on that request; {@code OperateLogDO} is tenant-scoped, and the {@code @LogRecord}
 * aspect hands its insert to {@code OperateLogCommonApi#createOperateLogAsync}. With no tenant on the
 * request thread the async insert fails with {@code TenantContextHolder 不存在租户编号} and one audit
 * row disappears silently.
 *
 * <p>This pins the whole chain: a verified token publishes its tenant (the fix), and the {@code @Async}
 * audit hop inherits it from the request thread. Before the fix the token is verified but no tenant is
 * published, so the async thread sees {@code null} and the last assertion fails. The executors are the
 * same shape as the application: several {@code TaskExecutor} beans and no bean named
 * {@code taskExecutor}, so Spring falls back to its own per-task executor.
 *
 * <p>已批准的 AI 写所产生的审计行，必须落在调用方的租户下。
 *
 * <p>AI 工具写先被扣下、再在一条带 bearer 令牌却没有 {@code tenant-id} 头的请求上执行。生成模块自己的表
 * 不是租户表，故那条请求过去根本没人建立租户；而 {@code OperateLogDO} 是租户表，{@code @LogRecord}
 * 又把它的插入交给 {@code OperateLogCommonApi#createOperateLogAsync}。请求线程上没有租户，异步插入就抛
 * {@code TenantContextHolder 不存在租户编号}，一条审计静默消失。
 *
 * <p>本测试钉住整条链：已验证的令牌发布它的租户（修复点），随后 {@code @Async} 审计这一跳从请求线程
 * 继承它。修复前令牌验过了却不发布租户，异步线程看到的是 {@code null}，最后一条断言即红。执行器与
 * 应用同形：多个 {@code TaskExecutor} bean、没有名为 {@code taskExecutor} 的 bean，于是 Spring 退回
 * 自己那个每任务新建线程的执行器。
 */
class YudaoAsyncAuditTenantTest {

    @Test
    void theApprovedWriteAuditSeesTheTokenTenant() throws InterruptedException {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.register(YudaoAsyncAutoConfiguration.class);
            context.registerBean("applicationTaskExecutor", ThreadPoolTaskExecutor.class,
                    () -> newPool("application-task-"));
            context.registerBean("notifyThreadPoolTaskExecutor", ThreadPoolTaskExecutor.class,
                    () -> newPool("notify-task-"));
            context.registerBean(CapturingRecorder.class);
            context.registerBean(AsyncAuditApi.class);
            context.refresh();

            YudaoCallerAuthenticator authenticator = new YudaoCallerAuthenticator(
                    new SecurityProperties(), verifiedTokenApi(241L, 33L));
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.addHeader("Authorization", "Bearer the-token");

            String callerThread = Thread.currentThread().getName();
            try {
                assertNotNull(authenticator.authenticate(request), "the token must verify / 令牌必须验证通过");

                OperateLogCommonApi audit = context.getBean(OperateLogCommonApi.class);
                audit.createOperateLogAsync(new OperateLogCreateReqDTO());

                CapturingRecorder seen = context.getBean(CapturingRecorder.class);
                assertTrue(seen.done.await(10, TimeUnit.SECONDS),
                        "the async audit write never ran / 异步审计写入没有执行");
                assertNotEquals(callerThread, seen.threadName.get(),
                        "the write must run on another thread / 写入必须在另一条线程上");
                assertEquals(33L, seen.tenantSeen.get(),
                        "the async audit must inherit the caller's tenant / 异步审计必须继承调用方的租户");
            } finally {
                TenantContextHolder.clear();
            }
        }
    }

    private static OAuth2TokenCommonApi verifiedTokenApi(Long userId, Long tenantId) {
        OAuth2AccessTokenCheckRespDTO verified = new OAuth2AccessTokenCheckRespDTO();
        verified.setUserId(userId);
        verified.setUserType(UserTypeEnum.ADMIN.getValue());
        verified.setTenantId(tenantId);
        OAuth2TokenCommonApi tokens = mock(OAuth2TokenCommonApi.class);
        when(tokens.checkAccessToken("the-token")).thenReturn(verified);
        return tokens;
    }

    private static ThreadPoolTaskExecutor newPool(String prefix) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix(prefix);
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(16);
        return executor;
    }

    /** What the async thread actually saw; kept outside the proxied bean so the test can read it. */
    static class CapturingRecorder {

        private final CountDownLatch done = new CountDownLatch(1);
        private final AtomicReference<Long> tenantSeen = new AtomicReference<>();
        private final AtomicReference<String> threadName = new AtomicReference<>();

        void capture() {
            tenantSeen.set(TenantContextHolder.getTenantId());
            threadName.set(Thread.currentThread().getName());
            done.countDown();
        }
    }

    /** A stand-in for the system module's API: the {@code @Async} default method lands here. */
    static class AsyncAuditApi implements OperateLogCommonApi {

        private final CapturingRecorder recorder;

        AsyncAuditApi(CapturingRecorder recorder) {
            this.recorder = recorder;
        }

        @Override
        public void createOperateLog(OperateLogCreateReqDTO createReqDTO) {
            recorder.capture();
        }
    }

}
