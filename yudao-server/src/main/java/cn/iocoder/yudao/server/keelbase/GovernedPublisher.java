// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import org.springframework.ai.tool.ToolCallbackProvider;

/**
 * <p>The one tool shape an MCP-enabled host may publish: a provider whose every callback executes
 * through {@link cn.com.keelbase.runtime.engine.GovernedExecutionEngine}. The runtime guard
 * ({@link YudaoMcpGovernanceDeclarationGuard}) accepts a tool-bearing bean only when it is this shape;
 * any other {@code ToolCallback}, {@code List<ToolCallback>} or {@code ToolCallbackProvider} bean is
 * refused at startup, because Spring AI would publish it on a path the engine cannot see.
 *
 * <p>The marker is the statement, not the class name: a future publisher has to implement this
 * interface, and the guard then still demands that each call reach the engine (a shape alone is not a
 * grant — the callback bodies are what the engine judges).
 *
 * <p>开 MCP 的宿主唯一可发布的工具形状：一个 provider，其中每个回调都经
 * {@link cn.com.keelbase.runtime.engine.GovernedExecutionEngine} 执行。运行期守卫
 * （{@link YudaoMcpGovernanceDeclarationGuard}）只在工具型 bean 是这个形状时放行；其它
 * {@code ToolCallback}、{@code List<ToolCallback>} 或 {@code ToolCallbackProvider} bean 启动即拒，
 * 因为 Spring AI 会把它们发布在一条引擎看不见的路径上。
 *
 * <p>这个标记本身就是声明，不是类名：日后的发布者必须实现它，而守卫仍然要求每次调用落进引擎 ——
 * 形状本身不是授权，被引擎裁决的是回调的执行体。
 */
public interface GovernedPublisher extends ToolCallbackProvider {
}
