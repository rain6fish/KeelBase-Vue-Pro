package cn.iocoder.yudao.module.ai.framework.ai.core;

import org.springframework.ai.tool.ToolCallback;

/**
 * The seam that puts a model-facing {@link ToolCallback} under this deployment's governance.
 *
 * <p>The chat path resolves a role's tool names through {@link YudaoToolCallbackResolver} and hands
 * the callbacks straight to {@code ChatOptions}. That bypasses the runtime's engine: no risk level, no
 * identity check, no confirmation and no audit row. This interface is the module's side of the fix —
 * the module stays unaware of KeelBase, so it only names a {@link ToolCallback} and a few primitives.
 *
 * <p>The host implementation decides which names it owns; a name it does not own must be returned
 * unchanged, so a deployment that does not govern every tool keeps the callbacks it always had.
 *
 * 把一个模型可见的 {@link ToolCallback} 纳入本部署治理的那条缝。
 *
 * <p>聊天路径经 {@link YudaoToolCallbackResolver} 解析角色的工具名，然后把回调直接交给 {@code ChatOptions}。
 * 这条路绕开了运行时的引擎：没有风险级、没有身份校验、没有确认、不写审计行。本接口是模块这一侧的做法 ——
 * 模块对 KeelBase 一无所知，因此这里只出现 {@link ToolCallback} 与几个基本类型。
 *
 * <p>哪个名字归宿主管，由宿主的实现决定；不归它管的名字必须原样返回，于是没有治理全部工具的部署，拿到的
 * 仍是它一贯拿到的那些回调。
 */
public interface ChatToolGovernor {

    /**
     * Wraps one resolved callback, or returns it unchanged when this deployment does not govern it.
     *
     * <p>The caller and the conversation are passed in because they are known while the prompt is
     * assembled and cannot be recovered on the thread the model later calls the tool from.
     *
     * 包装一个已解析的回调；本部署不管这个名字时，原样返回。
     *
     * <p>调用方与会话号在**装配 prompt 时**就传进来：模型之后真正调用工具的那条线程上，这两样已经取不到了。
     *
     * @param toolName       the name the role asked for / 角色请求的工具名
     * @param delegate       the callback the resolver produced / 解析器产出的回调
     * @param userId         the caller, or {@code null} when there is none / 调用方，没有时为 {@code null}
     * @param conversationId the chat conversation, or {@code null} / 聊天会话号，没有时为 {@code null}
     * @return the governed callback, or {@code delegate} unchanged / 受治理的回调，或原样的 {@code delegate}
     */
    ToolCallback govern(String toolName, ToolCallback delegate, Long userId, Long conversationId);

    /**
     * Wraps one resolved callback for a chat path that must fail closed. Unlike {@link #govern}, a name
     * this deployment does not govern is refused, not returned unchanged. A deployment that governs
     * every chat tool overrides this; the default keeps the module-only behavior.
     *
     * 为必须失败关闭的聊天路径包装一个已解析回调。与 {@link #govern} 不同，本部署不治理的名字会被拒绝，
     * 而不是原样返回。治理全部聊天工具的部署覆盖本方法；默认实现保持只有模块时的行为。
     *
     * @param toolName       the name the role asked for / 角色请求的工具名
     * @param delegate       the callback the resolver produced / 解析器产出的回调
     * @param userId         the caller, or {@code null} when there is none / 调用方，没有时为 {@code null}
     * @param conversationId the chat conversation, or {@code null} / 聊天会话号，或 {@code null}
     * @return the governed or refused callback / 受治理或被拒绝的回调
     */
    default ToolCallback governOrRefuse(String toolName, ToolCallback delegate,
                                        Long userId, Long conversationId) {
        return govern(toolName, delegate, userId, conversationId);
    }
}
