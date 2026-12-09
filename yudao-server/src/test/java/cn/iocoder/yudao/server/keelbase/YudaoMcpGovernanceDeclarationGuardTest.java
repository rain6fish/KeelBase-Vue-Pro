// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

/**
 * <p>The guard's two facts, in every combination the deployment can produce. A context that would
 * mount the MCP server (enabled true, or the key absent and Spring AI's default true) must not start
 * while {@code keelbase.coverage.host-own-ai-path} is false or absent; the deployment's own
 * {@code enabled=false} must start without a declaration.
 *
 * <p><b>These tests can go red.</b> If the guard stopped treating a missing key as enabled, the
 * Spring AI default-on case would start an unchecked server; if it stopped reading the declaration,
 * an MCP-enabled deployment could keep under-reporting the gap; if it blocked the default-off state,
 * every ordinary startup would fail.
 *
 * 守卫的两个事实，按部署可能产生的每种组合。会挂载 MCP 服务端的上下文（enabled=true，或键缺失而
 * Spring AI 默认启用）不得在 `keelbase.coverage.host-own-ai-path` 为 false 或缺失时启动；本部署自己的
 * `enabled=false` 则不要求任何声明。
 *
 * <p><b>这些测试是可以变红的。</b>若守卫不再把缺失键当成启用，Spring AI 默认启用的用例就会放过一个
 * 未检查的服务端；若它不再读声明，一个开着 MCP 的部署就能继续少报缺口；若它挡住默认关，每一次普通启动都会失败。
 */
class YudaoMcpGovernanceDeclarationGuardTest {

    @Test
    void anEnabledServerWithNoDeclarationRefusesToStart() {
        assertRefused(Map.of("spring.ai.mcp.server.enabled", "true"));
    }

    @Test
    void anEnabledServerWithTheDeclarationFalseRefusesToStart() {
        assertRefused(Map.of(
                "spring.ai.mcp.server.enabled", "true",
                "keelbase.coverage.host-own-ai-path", "false"));
    }

    @Test
    void aMissingKeyIsTreatedAsEnabledLikeSpringAiDefaultsItOn() {
        assertRefused(Map.of("keelbase.coverage.host-own-ai-path", "false"));
        assertRefused(Map.of());
    }

    @Test
    void anEnabledServerWithTheDeclarationRaisedStarts() {
        try (AnnotationConfigApplicationContext context = refresh(Map.of(
                "spring.ai.mcp.server.enabled", "true",
                "keelbase.coverage.host-own-ai-path", "true"))) {
            assertTrue(context.containsBean("yudaoMcpGovernanceDeclarationGuard"),
                    "the guard must be a bean of this context");
        }
    }

    @Test
    void aMissingKeyWithTheDeclarationRaisedStarts() {
        try (AnnotationConfigApplicationContext context =
                     refresh(Map.of("keelbase.coverage.host-own-ai-path", "true"))) {
            assertTrue(context.containsBean("yudaoMcpGovernanceDeclarationGuard"));
        }
    }

    @Test
    void theDeploymentDefaultOffNeedsNoDeclaration() {
        try (AnnotationConfigApplicationContext context =
                     refresh(Map.of("spring.ai.mcp.server.enabled", "false"))) {
            assertTrue(context.containsBean("yudaoMcpGovernanceDeclarationGuard"));
        }
    }

    private static void assertRefused(Map<String, Object> properties) {
        Throwable failure = assertThrows(Throwable.class, () -> refresh(properties));
        Throwable root = failure;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        assertTrue(root instanceof IllegalStateException,
                "expected the guard to refuse with IllegalStateException, got " + failure);
        assertTrue(root.getMessage().contains(YudaoMcpGovernanceDeclarationGuard.HOST_OWN_AI_PATH),
                "the refusal must name the declaration to fix: " + root.getMessage());
    }

    private static AnnotationConfigApplicationContext refresh(Map<String, Object> properties) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        if (!properties.isEmpty()) {
            context.getEnvironment().getPropertySources()
                    .addFirst(new MapPropertySource("guard-test", properties));
        }
        context.register(YudaoMcpGovernanceDeclarationGuard.class);
        context.refresh();
        return context;
    }
}
