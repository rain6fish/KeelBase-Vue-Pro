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
 * <p>Refuses to start an MCP-enabled host that publishes at least one tool-bearing bean while still
 * claiming to have no AI path outside the governance engine.
 *
 * <p>The MCP server aggregates every {@code ToolCallback} bean, every {@code List<ToolCallback>} bean
 * and every {@code ToolCallbackProvider} bean into tools whose {@code tools/call} executes directly —
 * no {@code GovernedExecutionEngine}, no identity, no confirmation and no audit row. The coverage
 * statement's {@code keelbase.coverage.host-own-ai-path} is the deployment's statement that such a
 * path does not exist; leaving it {@code false} while such a tool is published makes the statement
 * suppress the high-severity {@code host-ai-path-not-governed} gap, so the statement under-reports.
 *
 * <p>This guard makes the two facts impossible to leave inconsistent by accident. It runs at the end
 * of singleton instantiation, before the web server is started, so an inconsistent deployment fails
 * its launch instead of serving with a statement it cannot stand behind.
 *
 * <p><b>An absent key means enabled.</b> Spring AI's {@code McpServerProperties.enabled} defaults to
 * {@code true}, so a deployment that deletes the key still mounts the server. This check therefore
 * treats a missing {@code spring.ai.mcp.server.enabled} the same way. The deployment's own
 * {@code application.yaml} writes {@code false}, which is the only value that leaves the guard asleep.
 *
 * <p><b>Zero tool-bearing beans needs no declaration.</b> An enabled server with nothing to publish
 * has no path outside the engine, so requiring {@code host-own-ai-path=true} would over-report a gap
 * that does not exist. The detection mirrors Spring AI's aggregation inputs: single {@code ToolCallback}
 * beans, {@code List<ToolCallback>} beans (queried by generic type), single {@code ToolCallbackProvider}
 * beans and {@code List<ToolCallbackProvider>} beans.
 *
 * <p><b>Conservative on client-tool providers.</b> The guard also counts {@code SyncMcpToolCallbackProvider}
 * and {@code AsyncMcpToolCallbackProvider} beans as tool-bearing, although Spring AI's aggregation filters
 * them out unless {@code spring.ai.mcp.server.expose-mcp-client-tools=true}. This is a deliberate bias
 * toward over-reporting: it can demand a declaration for a provider the current settings would not expose,
 * but it cannot silently miss one that they would.
 *
 * <p>It does not govern the tools and does not change the gate. It only refuses to pretend that an
 * ungoverned path is governed.
 *
 * MCP 已启用、且上下文中存在工具型 bean、却仍声明宿主没有一条不经治理引擎的 AI 路径时，拒绝启动。
 *
 * <p>MCP 服务端会把每个 {@code ToolCallback} bean、每个 {@code List<ToolCallback>} bean 与每个
 * {@code ToolCallbackProvider} bean 聚合成工具，一次 {@code tools/call} 直接执行它们——不经
 * {@code GovernedExecutionEngine}、没有身份、没有确认、也不写审计行。覆盖声明里的
 * {@code keelbase.coverage.host-own-ai-path} 就是部署方「不存在这样一条路」的申报；发布着这样的工具
 * 而它仍为 {@code false}，这份声明就会抑制 high 级的 {@code host-ai-path-not-governed} 缺口，即**少报**。
 *
 * <p>本守卫让这两件事不可能被**不小心**留在不一致的状态：它在单例装配结束时、Web 容器启动之前运行，
 * 配置不一致的部署在起服时即失败，而不是带着一份站不住的声明对外服务。
 *
 * <p><b>键缺失等于启用。</b>Spring AI 的 {@code McpServerProperties.enabled} 默认是 {@code true}，故一个删掉该键
 * 的部署仍会挂载服务端；本检查因此把缺失的 {@code spring.ai.mcp.server.enabled} 也当成启用。本部署自己的
 * {@code application.yaml} 写的是 {@code false}——只有这个值会让守卫保持沉默。
 *
 * <p><b>零工具型 bean 不要求声明。</b>已启用的服务端没有可发布的工具，就没有引擎之外的路径；此时仍要求
 * {@code host-own-ai-path=true} 会把一条并不存在的缺口多报出来。检测与 Spring AI 的聚合输入一致：单个
 * {@code ToolCallback} bean、{@code List<ToolCallback>} bean（按泛型类型查）、单个 {@code ToolCallbackProvider}
 * bean 与 {@code List<ToolCallbackProvider>} bean。
 *
 * <p><b>对客户端工具 provider 取保守口径。</b>守卫把 {@code SyncMcpToolCallbackProvider} 与
 * {@code AsyncMcpToolCallbackProvider} bean 也计为工具型，尽管 Spring AI 的聚合在
 * {@code spring.ai.mcp.server.expose-mcp-client-tools=true} 之外会过滤掉它们。这是刻意偏向多报：它可能为
 * 当前设置下不会暴露的 provider 要求声明，但不会漏掉这些设置下确实会暴露的 provider。
 *
 * <p>它不治理工具、也不改认证闸；它只拒绝把一条未受治理的路说成受治理。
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
        boolean hostOwnAiPath = environment.getProperty(HOST_OWN_AI_PATH, Boolean.class, false);
        if (hostOwnAiPath) {
            return;
        }
        if (!hasToolBearingBeans()) {
            return;
        }
        throw new IllegalStateException(
                "MCP server is enabled (spring.ai.mcp.server.enabled is true, or the key is absent and "
                        + "Spring AI's default is true) and the context publishes tool-bearing beans, while "
                        + HOST_OWN_AI_PATH + " is not true. "
                        + "The MCP server exposes those tool callbacks on a path that does not pass "
                        + "through the governance engine, so the coverage statement would suppress the "
                        + "host-ai-path-not-governed gap. Remove the tool-bearing beans, keep the MCP server "
                        + "off, or declare " + HOST_OWN_AI_PATH + "=true so the gap is reported.\n"
                        + "\n"
                        + "MCP 服务端已启用（spring.ai.mcp.server.enabled 为 true，或该键缺失而 Spring AI 默认启用），"
                        + "且上下文发布了工具型 bean，但 " + HOST_OWN_AI_PATH + " 不为 true。MCP 服务端会在一条不经"
                        + "治理引擎的路径上暴露这些工具回调，覆盖声明因此会抑制 host-ai-path-not-governed 缺口。"
                        + "请移除工具型 bean、关闭 MCP 服务端，或声明 " + HOST_OWN_AI_PATH + "=true，让该缺口如实出现。");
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
