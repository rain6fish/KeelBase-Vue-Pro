package cn.iocoder.yudao.module.ai.framework.ai.core;

import cn.iocoder.yudao.module.ai.tool.method.PersonToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;
import org.springframework.stereotype.Component;

/**
 * Resolves a tool name through Spring AI first, then through the sample callbacks held outside MCP
 * aggregation.
 *
 * <p>{@link ToolCallbackResolver} is fed only by Spring AI's aggregated tool beans. While the MCP
 * server is on, the sample bean is absent on purpose, so the framework resolver returns {@code null}
 * for the eight {@code ps_*} names. Falling back to {@link PersonToolCallbacks} keeps the chat path
 * and the admin tool-name check working without making those callbacks visible to MCP.
 *
 * <p>先经 Spring AI 解析工具名，再回退到放在 MCP 聚合之外的示例回调。
 *
 * <p>{@link ToolCallbackResolver} 的输入只有 Spring AI 聚合的那些工具 bean。开 MCP 时示例 bean 被有意
 * 移除，框架解析器对八个 {@code ps_*} 名字会返回 {@code null}；回退到 {@link PersonToolCallbacks} 既保住
 * 聊天路径与管理端的工具名校验，又不让这些回调对 MCP 可见。
 */
@Component
public class YudaoToolCallbackResolver {

    private final ToolCallbackResolver toolCallbackResolver;
    private final PersonToolCallbacks personToolCallbacks;

    public YudaoToolCallbackResolver(ToolCallbackResolver toolCallbackResolver,
                                     PersonToolCallbacks personToolCallbacks) {
        this.toolCallbackResolver = toolCallbackResolver;
        this.personToolCallbacks = personToolCallbacks;
    }

    public ToolCallback resolve(String toolName) {
        ToolCallback toolCallback = toolCallbackResolver.resolve(toolName);
        return toolCallback != null ? toolCallback : personToolCallbacks.resolve(toolName);
    }
}
