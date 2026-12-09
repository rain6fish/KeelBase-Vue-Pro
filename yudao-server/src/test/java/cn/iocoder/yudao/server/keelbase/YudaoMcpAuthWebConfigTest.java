// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import cn.com.keelbase.runtime.security.CallerAuthenticator;
import cn.iocoder.yudao.framework.common.biz.system.permission.PermissionCommonApi;
import cn.iocoder.yudao.framework.security.config.SecurityProperties;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.web.servlet.FilterRegistrationBean;

/**
 * <p>When the gate is installed. The condition has to match Spring AI's own switch, including its
 * default: the server is on when {@code spring.ai.mcp.server.enabled} is {@code true} or absent, and
 * off only when it is explicitly {@code false}. The deployment writes {@code false} today, so an
 * explicit {@code false} must mean "not installed" — while a missing key must mean "installed",
 * because the server would be on then. The registered patterns must also cover the trailing-slash form
 * of each endpoint, or a request to {@code /mcp/} would leave the gate behind at the servlet mapping.
 *
 * <p><b>These tests can go red.</b> If the condition forgot {@code matchIfMissing = true}, the
 * missing-key case would leave the server on and the door off; if it ignored {@code false}, the
 * default-off case would change behaviour by answering 401 on paths that serve nothing; if the
 * patterns dropped the slash form, the trailing-slash case would stop being gated.
 *
 * 闸在什么时候装配。条件必须与 Spring AI 自己的开关同形，连默认值也一致：`spring.ai.mcp.server.enabled`
 * 为 `true` 或缺失时服务端是开的，只有显式 `false` 才是关的。本部署今天写的是 `false`，故显式 `false` 必须
 * 等于「不装配」；而该键缺失必须等于「装配」，因为那时服务端会开着。登记的模式还必须覆盖每个端点的带尾斜杠
 * 形式，否则 `/mcp/` 会在 servlet 映射处把闸留在后面。
 *
 * <p><b>这些测试是可以变红的。</b>若条件漏了 `matchIfMissing = true`，键缺失的用例就会变成「服务端开、门没
 * 装」；若它无视 `false`，默认关的用例就会在一个本不提供服务的路径上答 401；若模式丢了尾斜杠形式，
 * 尾斜杠用例就不再被闸住。
 */
class YudaoMcpAuthWebConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(YudaoMcpAuthWebConfig.class)
            .withBean(SecurityProperties.class, SecurityProperties::new)
            .withBean(CallerAuthenticator.class, () -> mock(CallerAuthenticator.class))
            .withBean(PermissionCommonApi.class, () -> mock(PermissionCommonApi.class));

    @Test
    void anExplicitFalseInstallsNothing() {
        runner.withPropertyValues("spring.ai.mcp.server.enabled=false")
                .run(context -> assertFalse(context.containsBean("yudaoMcpAuthGate"),
                        "the deployment's default off must leave the request path untouched"));
    }

    @Test
    void anExplicitTrueInstallsTheGate() {
        runner.withPropertyValues("spring.ai.mcp.server.enabled=true")
                .run(context -> assertTrue(context.containsBean("yudaoMcpAuthGate")));
    }

    @Test
    void aMissingKeyInstallsTheGateBecauseSpringAiDefaultsItOn() {
        runner.run(context -> assertTrue(context.containsBean("yudaoMcpAuthGate"),
                "Spring AI's default is on; an absent key must not leave the server ungated"));
    }

    @Test
    void everyEndpointIsRegisteredInBothItsExactAndTrailingSlashForms() {
        runner.withPropertyValues("spring.ai.mcp.server.enabled=true")
                .run(context -> {
                    FilterRegistrationBean<?> registration =
                            context.getBean("yudaoMcpAuthGate", FilterRegistrationBean.class);
                    Set<String> patterns = Set.copyOf(registration.getUrlPatterns());

                    assertTrue(patterns.containsAll(Set.of(
                                    "/sse", "/sse/", "/mcp/message", "/mcp/message/", "/mcp", "/mcp/")),
                            "all three endpoints must be gated, slash form included: " + patterns);
                });
    }

    @Test
    void theCurrentSpringAiStreamableKeyIsPreferredOverTheLegacyOne() {
        runner.withPropertyValues(
                        "spring.ai.mcp.server.enabled=true",
                        "spring.ai.mcp.server.streamable-http.mcp-endpoint=/rpc")
                .run(context -> {
                    FilterRegistrationBean<?> registration =
                            context.getBean("yudaoMcpAuthGate", FilterRegistrationBean.class);

                    assertTrue(Set.copyOf(registration.getUrlPatterns()).contains("/rpc"),
                            "the 2.0.1 key names the mounted route and must be gated");
                    assertFalse(Set.copyOf(registration.getUrlPatterns()).contains("/mcp"),
                            "the legacy default must not shadow the configured route");
                });
    }
}
