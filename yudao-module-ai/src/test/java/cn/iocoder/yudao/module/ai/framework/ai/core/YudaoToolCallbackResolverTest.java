package cn.iocoder.yudao.module.ai.framework.ai.core;

import cn.iocoder.yudao.module.ai.tool.method.PersonToolCallbacks;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The fallback that keeps the host's sample callbacks usable while MCP aggregation cannot see them.
 * 在 MCP 聚合看不见示例回调时，仍让宿主能解析它们的回退逻辑。
 */
class YudaoToolCallbackResolverTest {

    @Test
    void fallsBackToTheHolderWhenTheFrameworkResolverHasNoMatch() {
        ToolCallback sample = callback("ps_get_all_persons");
        YudaoToolCallbackResolver resolver = new YudaoToolCallbackResolver(
                mock(ToolCallbackResolver.class), new PersonToolCallbacks(new ToolCallback[]{sample}));

        assertSame(sample, resolver.resolve("ps_get_all_persons"));
    }

    @Test
    void prefersTheFrameworkResolverWhenItMatches() {
        ToolCallback framework = callback("infra_tool");
        ToolCallback sample = callback("infra_tool");
        ToolCallbackResolver frameworkResolver = mock(ToolCallbackResolver.class);
        when(frameworkResolver.resolve("infra_tool")).thenReturn(framework);
        YudaoToolCallbackResolver resolver = new YudaoToolCallbackResolver(
                frameworkResolver, new PersonToolCallbacks(new ToolCallback[]{sample}));

        assertSame(framework, resolver.resolve("infra_tool"));
    }

    @Test
    void returnsNullWhenNeitherSideKnowsTheName() {
        YudaoToolCallbackResolver resolver = new YudaoToolCallbackResolver(
                mock(ToolCallbackResolver.class),
                new PersonToolCallbacks(new ToolCallback[]{callback("ps_get_all_persons")}));

        assertNull(resolver.resolve("ps_missing_tool"));
    }

    @Test
    void theHolderIndexesCallbacksByTheirDefinitionName() {
        ToolCallback first = callback("ps_get_all_persons");
        ToolCallback second = callback("ps_create_person");
        PersonToolCallbacks holder = new PersonToolCallbacks(new ToolCallback[]{first, second});

        assertSame(first, holder.resolve("ps_get_all_persons"));
        assertSame(second, holder.resolve("ps_create_person"));
        assertNull(holder.resolve(null));
        assertNull(holder.resolve("unknown"));
    }

    private static ToolCallback callback(String name) {
        ToolCallback callback = mock(ToolCallback.class);
        when(callback.getToolDefinition()).thenReturn(ToolDefinition.builder()
                .name(name).description("test").inputSchema("{}").build());
        return callback;
    }
}
