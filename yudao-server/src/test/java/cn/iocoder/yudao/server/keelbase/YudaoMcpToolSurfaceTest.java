// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cn.iocoder.yudao.module.ai.framework.ai.config.AiAutoConfiguration;
import cn.iocoder.yudao.module.ai.framework.ai.core.YudaoToolCallbackResolver;
import cn.iocoder.yudao.module.ai.tool.method.PersonServiceImpl;
import cn.iocoder.yudao.module.ai.tool.method.PersonToolCallbacks;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.ResolvableType;
import org.springframework.core.env.MapPropertySource;

/**
 * <p>The upstream module's sample bean publishes no tool. The bean
 * {@code AiAutoConfiguration.toolCallbacks} is upstream's eight {@code ps_*} callbacks, and Spring AI's
 * MCP server would turn every such bean into a tool that runs straight against
 * {@code PersonServiceImpl} — outside the governance engine. The bean is now conditioned on the server
 * being off, so with {@code enabled=true} this context holds zero {@code ToolCallback} beans, zero
 * {@code List<ToolCallback>} beans and zero {@code ToolCallbackProvider} beans.
 *
 * <p>Route B's host-owned governed publisher lives in {@code yudao-server} and is tested by
 * {@code YudaoMcpGovernedToolsTest}; this class pins the upstream module alone, so removing the
 * condition still turns it red.
 *
 * <p>The disabled case is the positive control: with the deployment's own {@code enabled=false} the bean
 * is still there and still yields the eight callbacks, so the condition removed exactly the MCP-on
 * surface and nothing else.
 *
 * <p><b>These tests can go red.</b> Drop the condition and the enabled case sees one {@code List} bean
 * with eight callbacks; remove the bean outright and the disabled case loses its eight.
 *
 * <p>上游模块的示例 bean 不发布工具。该 bean {@code AiAutoConfiguration.toolCallbacks} 是上游的八个
 * {@code ps_*} 回调，Spring AI 的 MCP 服务端会把这样的 bean 变成工具，直接操作 {@code PersonServiceImpl}——
 * 落在治理引擎之外。该 bean 现在以「服务端关闭」为条件，故 {@code enabled=true} 时本上下文里
 * {@code ToolCallback} bean、{@code List<ToolCallback>} bean 与 {@code ToolCallbackProvider} bean 均为零。
 *
 * <p>路线 B 的宿主受治理发布器在 {@code yudao-server}，由 {@code YudaoMcpGovernedToolsTest} 钉住；本类
 * 只钉上游模块，故去掉条件仍会让它变红。
 *
 * <p>关闭用例是正向对照：本部署自己的 {@code enabled=false} 下该 bean 仍在，仍产出八个回调，说明条件只移除了
 * 「开 MCP」时的那一面，别的都没动。
 *
 * <p><b>这些测试是可以变红的。</b>去掉条件，开 MCP 的用例会看到一个含八个回调的 {@code List} bean；直接删掉
 * 该 bean，关闭用例就少了这八个。
 */
class YudaoMcpToolSurfaceTest {

    private static final ResolvableType LIST_OF_TOOL_CALLBACKS =
            ResolvableType.forClassWithGenerics(List.class, ToolCallback.class);
    private static final ResolvableType LIST_OF_TOOL_CALLBACK_PROVIDERS =
            ResolvableType.forClassWithGenerics(List.class, ToolCallbackProvider.class);

    @Test
    void anEnabledUpstreamModulePublishesNoTool() {
        try (AnnotationConfigApplicationContext context = refresh(true)) {
            assertEquals(0, context.getBeanNamesForType(ToolCallback.class).length,
                    "no ToolCallback bean may exist while the MCP server is on");
            assertEquals(0, context.getBeanNamesForType(LIST_OF_TOOL_CALLBACKS).length,
                    "no List<ToolCallback> bean may exist while the MCP server is on");
            assertEquals(0, context.getBeanNamesForType(ToolCallbackProvider.class).length);
            assertEquals(0, context.getBeanNamesForType(LIST_OF_TOOL_CALLBACK_PROVIDERS).length);
            PersonToolCallbacks personToolCallbacks = context.getBean(PersonToolCallbacks.class);
            assertEquals(8, personToolCallbacks.asList().size(),
                    "the chat path keeps the eight callbacks while MCP is on");
            assertNotNull(personToolCallbacks.resolve("ps_get_all_persons"),
                    "chat resolves a ps_* name through the holder while MCP is on");
        }
    }

    @Test
    void theDefaultOffStateKeepsTheSampleEightCallbacks() {
        try (AnnotationConfigApplicationContext context = refresh(false)) {
            String[] names = context.getBeanNamesForType(LIST_OF_TOOL_CALLBACKS);
            assertEquals(1, names.length, "the sample bean is the one List<ToolCallback> bean while off");
            assertEquals("toolCallbacks", names[0]);
            List<?> callbacks = context.getBean("toolCallbacks", List.class);
            assertEquals(8, callbacks.size(), "upstream's sample carries the eight ps_* callbacks");
            assertTrue(callbacks.stream().allMatch(ToolCallback.class::isInstance));
            PersonToolCallbacks personToolCallbacks = context.getBean(PersonToolCallbacks.class);
            assertEquals(8, personToolCallbacks.asList().size(),
                    "the holder and the aggregated bean share the same eight callbacks");
            assertNotNull(personToolCallbacks.resolve("ps_get_all_persons"));
        }
    }

    @Test
    void chatResolutionFallsBackToTheHolderWhileMcpIsOn() {
        try (AnnotationConfigApplicationContext context = refresh(true)) {
            ToolCallback resolved = context.getBean(YudaoToolCallbackResolver.class)
                    .resolve("ps_get_all_persons");
            assertNotNull(resolved, "chat must still resolve a ps_* name while MCP is on");
            assertEquals("ps_get_all_persons", resolved.getToolDefinition().name());
        }
    }

    private static AnnotationConfigApplicationContext refresh(boolean enabled) {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("surface-test",
                Map.of("spring.ai.mcp.server.enabled", Boolean.toString(enabled))));
        context.register(AiAutoConfiguration.class, PersonServiceImpl.class,
                YudaoToolCallbackResolver.class, EmptyResolverConfig.class);
        context.refresh();
        return context;
    }

    @Configuration
    static class EmptyResolverConfig {

        @Bean
        ToolCallbackResolver emptyResolver() {
            return toolName -> null;
        }
    }
}
