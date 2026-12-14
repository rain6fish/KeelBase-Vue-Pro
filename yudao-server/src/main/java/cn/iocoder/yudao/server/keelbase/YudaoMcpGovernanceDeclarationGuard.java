// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import java.util.List;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.ListableBeanFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.core.ResolvableType;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * <p>Refuses to start an MCP-enabled host that publishes at least one tool-bearing bean.
 *
 * <p>The MCP server aggregates every {@code ToolCallback} bean, every {@code List<ToolCallback>} bean
 * and every {@code ToolCallbackProvider} bean into tools whose {@code tools/call} executes directly —
 * no {@code GovernedExecutionEngine}, no identity, no confirmation and no audit row. Such a bean is
 * therefore a path outside the engine, and this deployment does not carry one: its tools reach a model
 * only through the runtime seam.
 *
 * <p><b>The coverage declaration does not exempt a bean.</b>
 * {@code keelbase.coverage.host-own-ai-path} is the deployment's statement that such a path exists, so
 * the runtime reports the {@code host-ai-path-not-governed} gap instead of suppressing it. Reporting a
 * gap is not governing the path: the declaration used to let the host start with a published bean, and
 * that exemption is gone. An MCP-enabled host must now keep the server off or publish no tool-bearing
 * bean; raising the declaration changes what the coverage statement says, not whether the bean runs.
 *
 * <p>This guard runs at the end of singleton instantiation, before the web server starts, so an
 * inconsistent deployment fails its launch instead of serving.
 *
 * <p><b>An absent key means enabled.</b> Spring AI's {@code McpServerProperties.enabled} defaults to
 * {@code true}, so a deployment that deletes the key still mounts the server. This check therefore
 * treats a missing {@code spring.ai.mcp.server.enabled} the same way. The deployment's own
 * {@code application.yaml} writes {@code false}, which is the only value that leaves the guard asleep.
 *
 * <p><b>Zero tool-bearing beans needs no declaration.</b> An enabled server with nothing to publish
 * has no path outside the engine, so it starts. The detection mirrors Spring AI's aggregation inputs:
 * single {@code ToolCallback} beans, {@code List<ToolCallback>} beans (queried by generic type), single
 * {@code ToolCallbackProvider} beans and {@code List<ToolCallbackProvider>} beans.
 *
 * <p><b>Conservative on client-tool providers.</b> The guard also counts
 * {@code SyncMcpToolCallbackProvider} and {@code AsyncMcpToolCallbackProvider} beans as tool-bearing,
 * although Spring AI's aggregation filters them out unless
 * {@code spring.ai.mcp.server.expose-mcp-client-tools=true}. This is a deliberate bias toward
 * over-reporting: it can demand a change for a provider the current settings would not expose, but it
 * cannot silently miss one that they would.
 *
 * <p>It does not govern the tools and does not change the gate. It only refuses to publish a path the
 * engine cannot see.
 *
 * MCP 已启用、且上下文中存在工具型 bean 时，拒绝启动。
 *
 * <p>MCP 服务端会把每个 {@code ToolCallback} bean、每个 {@code List<ToolCallback>} bean 与每个
 * {@code ToolCallbackProvider} bean 聚合成工具，一次 {@code tools/call} 直接执行它们——不经
 * {@code GovernedExecutionEngine}、没有身份、没有确认、也不写审计行。这样的 bean 就是一条引擎之外的
 * 路径，而本部署没有这样一条路：它的工具只经运行时那条缝到达模型。
 *
 * <p><b>覆盖声明不为 bean 豁免。</b>{@code keelbase.coverage.host-own-ai-path} 是部署方「存在这样一条路」
 * 的申报，运行时据此如实报出 {@code host-ai-path-not-governed} 缺口，而不是压制它。报缺口不是治理那条路：
 * 此前该声明能让带着已发布 bean 的宿主启动，这个豁免现在取消了。开 MCP 的宿主现在只有两条路——关掉服务端，
 * 或不发布任何工具型 bean；把声明抬成 true 改变的是覆盖声明的内容，不是那个 bean 跑不跑。
 *
 * <p>本守卫在单例装配结束时、Web 容器启动之前运行，配置不一致的部署在起服时即失败，而不是带着一条引擎看不见
 * 的路径对外服务。
 *
 * <p><b>键缺失等于启用。</b>Spring AI 的 {@code McpServerProperties.enabled} 默认是 {@code true}，故一个删掉该键
 * 的部署仍会挂载服务端；本检查因此把缺失的 {@code spring.ai.mcp.server.enabled} 也当成启用。本部署自己的
 * {@code application.yaml} 写的是 {@code false}——只有这个值会让守卫保持沉默。
 *
 * <p><b>零工具型 bean 不要求声明。</b>已启用的服务端没有可发布的工具，就没有引擎之外的路径，故照常启动。
 * 检测与 Spring AI 的聚合输入一致：单个 {@code ToolCallback} bean、{@code List<ToolCallback>} bean（按泛型
 * 类型查）、单个 {@code ToolCallbackProvider} bean 与 {@code List<ToolCallbackProvider>} bean。
 *
 * <p><b>对客户端工具 provider 取保守口径。</b>守卫把 {@code SyncMcpToolCallbackProvider} 与
 * {@code AsyncMcpToolCallbackProvider} bean 也计为工具型，尽管 Spring AI 的聚合在
 * {@code spring.ai.mcp.server.expose-mcp-client-tools=true} 之外会过滤掉它们。这是刻意偏向多报：它可能为
 * 当前设置下不会暴露的 provider 要求改动，但不会漏掉这些设置下确实会暴露的 provider。
 *
 * <p>它不治理工具、也不改认证闸；它只拒绝发布一条引擎看不见的路径。
 */
@Component
public class YudaoMcpGovernanceDeclarationGuard implements SmartInitializingSingleton {

    static final String MCP_SERVER_ENABLED = "spring.ai.mcp.server.enabled";
    static final String HOST_OWN_AI_PATH = "keelbase.coverage.host-own-ai-path";

    private final Environment environment;
    private final ListableBeanFactory beanFactory;

    public YudaoMcpGovernanceDeclarationGuard(Environment environment, ListableBeanFactory beanFactory) {
        this.environment = environment;
        this.beanFactory = beanFactory;
    }

    @Override
    public void afterSingletonsInstantiated() {
        // Absent means on: Spring AI's own default. Only an explicit `false` leaves the server off.
        // 缺失即开：这是 Spring AI 自己的默认；只有显式 `false` 才表示服务端关闭。
        boolean mcpServerEnabled = environment.getProperty(MCP_SERVER_ENABLED, Boolean.class, true);
        if (!mcpServerEnabled) {
            return;
        }
        // A published tool bean is a path the engine cannot see, and the coverage declaration does not
        // change what runs: it only reports the gap. Refuse the bean whatever the declaration says.
        //
        // 已发布的工具 bean 就是一条引擎看不见的路径，而覆盖声明并不改变跑什么——它只上报缺口。无论声明
        // 为何，都拒绝这个 bean。
        if (!hasToolBearingBeans()) {
            return;
        }
        throw new IllegalStateException(
                "MCP server is enabled (spring.ai.mcp.server.enabled is true, or the key is absent and "
                        + "Spring AI's default is true) and the context publishes tool-bearing beans. "
                        + "The MCP server exposes those tool callbacks on a path that does not pass "
                        + "through the governance engine, so the host must not publish them. Remove the "
                        + "tool-bearing beans or keep the MCP server off. " + HOST_OWN_AI_PATH
                        + " does not exempt a tool-bearing bean: the declaration reports the gap, it "
                        + "does not govern the path.\n"
                        + "\n"
                        + "MCP 服务端已启用（spring.ai.mcp.server.enabled 为 true，或该键缺失而 Spring AI 默认启用），"
                        + "且上下文发布了工具型 bean。MCP 服务端会在一条不经治理引擎的路径上暴露这些工具回调，故宿主"
                        + "不得发布它们。请移除工具型 bean，或关闭 MCP 服务端。" + HOST_OWN_AI_PATH
                        + " 不为工具型 bean 提供豁免：该声明只上报缺口，不治理这条路径。");
    }

    /**
     * Mirrors the inputs Spring AI's {@code ToolCallbackUtils.aggregateToolCallbacks} reads, so a bean
     * this check misses is a bean the MCP server would still publish.
     *
     * 与 Spring AI 的 {@code ToolCallbackUtils.aggregateToolCallbacks} 所读取的输入一致：本检查漏掉的
     * bean，就是 MCP 服务端仍会发布的 bean。
     */
    private boolean hasToolBearingBeans() {
        return hasBeanOfType(ToolCallback.class)
                || hasBeanOfType(ResolvableType.forClassWithGenerics(List.class, ToolCallback.class))
                || hasBeanOfType(ToolCallbackProvider.class)
                || hasBeanOfType(ResolvableType.forClassWithGenerics(List.class, ToolCallbackProvider.class));
    }

    private boolean hasBeanOfType(Class<?> type) {
        // `allowEagerInit=false`: this runs at the end of singleton instantiation, and a FactoryBean must
        // not be forced to produce an instance just to answer a type question. / 此处已在单例装配末尾，
        // 不为了回答类型问题而迫使 FactoryBean 产出实例。
        return beanFactory.getBeanNamesForType(type, true, false).length > 0;
    }

    private boolean hasBeanOfType(ResolvableType type) {
        return beanFactory.getBeanNamesForType(type, true, false).length > 0;
    }
}
