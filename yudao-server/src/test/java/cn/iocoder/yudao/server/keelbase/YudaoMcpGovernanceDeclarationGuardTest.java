// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cn.iocoder.yudao.module.ai.tool.method.PersonToolCallbacks;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.ResolvableType;
import org.springframework.core.env.MapPropertySource;

/**
 * <p>The guard's facts, in every combination the deployment can produce. A context that would mount the
 * MCP server (enabled true, or the key absent and Spring AI's default true) must not start while it
 * publishes a tool-bearing bean and {@code keelbase.coverage.host-own-ai-path} is false or absent. An
 * enabled server with zero tool-bearing beans starts without a declaration, and the deployment's own
 * {@code enabled=false} starts without one too.
 *
 * <p><b>These tests can go red.</b> If the guard stopped treating a missing key as enabled, the Spring AI
 * default-on case would start an unchecked server; if it stopped reading the declaration, an MCP-enabled
 * deployment could keep under-reporting the gap; if it stopped looking for tool-bearing beans, an enabled
 * host that publishes tools without a declaration would start; if it blocked the zero-tool or default-off
 * state, an honest startup would fail.
 *
 * 守卫的事实，按部署可能产生的每种组合。会挂载 MCP 服务端的上下文（enabled=true，或键缺失而 Spring AI
 * 默认启用）若发布了工具型 bean、且 `keelbase.coverage.host-own-ai-path` 为 false 或缺失，则不得启动；
 * 已启用但零工具型 bean 的上下文不要求声明；本部署自己的 `enabled=false` 也不要求。
 *
 * <p><b>这些测试是可以变红的。</b>若守卫不再把缺失键当成启用，Spring AI 默认启用的用例就会放过一个未检查的
 * 服务端；若它不再读声明，一个开着 MCP 的部署就能继续少报缺口；若它不再找工具型 bean，一个开 MCP 又发布工具
 * 却不声明的宿主就会启动；若它挡住零工具或默认关，一次如实的启动反而会失败。
 */
class YudaoMcpGovernanceDeclarationGuardTest {

    @Test
    void anEnabledServerWithNoToolBearersAndNoDeclarationStarts() {
        for (Map<String, Object> properties : List.of(
                Map.<String, Object>of("spring.ai.mcp.server.enabled", "true"),
                Map.<String, Object>of("spring.ai.mcp.server.enabled", "true",
                        "keelbase.coverage.host-own-ai-path", "false"))) {
            try (AnnotationConfigApplicationContext context = refresh(properties)) {
                assertTrue(context.containsBean("yudaoMcpGovernanceDeclarationGuard"),
                        "an enabled server with nothing to publish has no path outside the engine");
            }
        }
    }

    @Test
    void anEnabledServerPublishingAToolWithNoDeclarationRefusesToStart() {
        assertRefused(Map.of("spring.ai.mcp.server.enabled", "true"), SingleToolCallbackConfig.class);
        assertRefused(Map.of("spring.ai.mcp.server.enabled", "true",
                "keelbase.coverage.host-own-ai-path", "false"), SingleToolCallbackConfig.class);
    }

    @Test
    void everyAggregationShapeCountsAsAToolBearer() {
        assertRefused(Map.of("spring.ai.mcp.server.enabled", "true"), ToolCallbackListConfig.class);
        assertRefused(Map.of("spring.ai.mcp.server.enabled", "true"), ToolCallbackProviderConfig.class);
        assertRefused(Map.of("spring.ai.mcp.server.enabled", "true"), ToolCallbackProviderListConfig.class);
    }

    @Test
    void aMissingKeyIsTreatedAsEnabledLikeSpringAiDefaultsItOn() {
        assertRefused(Map.of(), SingleToolCallbackConfig.class);
        assertRefused(Map.of("keelbase.coverage.host-own-ai-path", "false"), SingleToolCallbackConfig.class);
    }

    @Test
    void anEnabledServerPublishingAToolWithTheDeclarationRaisedStarts() {
        try (AnnotationConfigApplicationContext context = refresh(Map.of(
                "spring.ai.mcp.server.enabled", "true",
                "keelbase.coverage.host-own-ai-path", "true"), SingleToolCallbackConfig.class)) {
            assertTrue(context.containsBean("yudaoMcpGovernanceDeclarationGuard"));
        }
    }

    @Test
    void aMissingKeyWithTheDeclarationRaisedStarts() {
        try (AnnotationConfigApplicationContext context = refresh(
                Map.of("keelbase.coverage.host-own-ai-path", "true"), SingleToolCallbackConfig.class)) {
            assertTrue(context.containsBean("yudaoMcpGovernanceDeclarationGuard"));
        }
    }

    @Test
    void theDeploymentDefaultOffNeedsNoDeclaration() {
        try (AnnotationConfigApplicationContext context = refresh(
                Map.of("spring.ai.mcp.server.enabled", "false"), SingleToolCallbackConfig.class)) {
            assertTrue(context.containsBean("yudaoMcpGovernanceDeclarationGuard"));
        }
    }

    @Test
    void aChatPrivateHolderIsNotAToolBearer() {
        try (AnnotationConfigApplicationContext context = refresh(
                Map.of("spring.ai.mcp.server.enabled", "true"), PersonToolCallbacksConfig.class)) {
            assertTrue(context.containsBean("yudaoMcpGovernanceDeclarationGuard"),
                    "a holder Spring AI does not aggregate publishes nothing to MCP");
        }
    }

    private static void assertRefused(Map<String, Object> properties, Class<?>... configurations) {
        Throwable failure = assertThrows(Throwable.class, () -> refresh(properties, configurations));
        Throwable root = failure;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        assertTrue(root instanceof IllegalStateException,
                "expected the guard to refuse with IllegalStateException, got " + failure);
        assertTrue(root.getMessage().contains(YudaoMcpGovernanceDeclarationGuard.HOST_OWN_AI_PATH),
                "the refusal must name the declaration to fix: " + root.getMessage());
    }

    private static AnnotationConfigApplicationContext refresh(Map<String, Object> properties,
                                                              Class<?>... configurations) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        if (!properties.isEmpty()) {
            context.getEnvironment().getPropertySources()
                    .addFirst(new MapPropertySource("guard-test", properties));
        }
        context.register(YudaoMcpGovernanceDeclarationGuard.class);
        if (configurations.length > 0) {
            context.register(configurations);
        }
        context.refresh();
        return context;
    }

    @Configuration
    static class SingleToolCallbackConfig {

        @Bean
        ToolCallback fixtureTool() {
            return mock(ToolCallback.class);
        }
    }

    @Configuration
    static class ToolCallbackListConfig {

        @Bean
        List<ToolCallback> fixtureTools() {
            return List.of(mock(ToolCallback.class));
        }
    }

    @Configuration
    static class ToolCallbackProviderConfig {

        @Bean
        ToolCallbackProvider fixtureProvider() {
            return mock(ToolCallbackProvider.class);
        }
    }

    @Configuration
    static class ToolCallbackProviderListConfig {

        @Bean
        List<ToolCallbackProvider> fixtureProviders() {
            return List.of(mock(ToolCallbackProvider.class));
        }
    }

    @Configuration
    static class PersonToolCallbacksConfig {

        @Bean
        PersonToolCallbacks fixtureHolder() {
            ToolCallback callback = mock(ToolCallback.class);
            when(callback.getToolDefinition()).thenReturn(ToolDefinition.builder()
                    .name("ps_get_all_persons").description("test").inputSchema("{}").build());
            return new PersonToolCallbacks(new ToolCallback[]{callback});
        }
    }
}
