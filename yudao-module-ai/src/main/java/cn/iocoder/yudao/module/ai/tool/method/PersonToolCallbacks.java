package cn.iocoder.yudao.module.ai.tool.method;

import org.springframework.ai.tool.ToolCallback;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Holds upstream's sample callbacks outside Spring AI's MCP aggregation.
 *
 * <p>Spring AI's MCP server publishes every {@code ToolCallback}, {@code List<ToolCallback>} and
 * {@code ToolCallbackProvider} bean. This holder is none of those shapes, so it stays invisible to
 * that aggregation while the chat path can still resolve the same callbacks by name.
 *
 * <p>把上游示例回调放在 Spring AI 的 MCP 聚合之外。
 *
 * <p>Spring AI 的 MCP 服务端会发布每个 {@code ToolCallback}、{@code List<ToolCallback>} 与
 * {@code ToolCallbackProvider} bean。本 holder 不属于这三种形状，因此对那次聚合不可见，而聊天路径
 * 仍可按名字解析到同一批回调。
 */
public final class PersonToolCallbacks {

    private final List<ToolCallback> callbacks;
    private final Map<String, ToolCallback> callbacksByName;

    public PersonToolCallbacks(ToolCallback[] callbacks) {
        this.callbacks = List.of(callbacks);
        Map<String, ToolCallback> byName = new LinkedHashMap<>();
        for (ToolCallback callback : this.callbacks) {
            byName.put(callback.getToolDefinition().name(), callback);
        }
        this.callbacksByName = Map.copyOf(byName);
    }

    public List<ToolCallback> asList() {
        return callbacks;
    }

    public ToolCallback resolve(String toolName) {
        return toolName != null ? callbacksByName.get(toolName) : null;
    }
}
