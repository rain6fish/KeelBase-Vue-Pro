// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * <p>Refuses to start an MCP-enabled host that still claims to have no AI path outside the governance
 * engine.
 *
 * <p>The MCP server registers the host's tool callbacks as tools. Today that is the eight {@code ps_*}
 * methods of {@code PersonService}, and a {@code tools/call} executes them directly — no
 * {@code GovernedExecutionEngine}, no identity, no confirmation and no audit row. The coverage
 * statement's {@code keelbase.coverage.host-own-ai-path} is the deployment's statement that such a
 * path does not exist; leaving it {@code false} while the server is on makes the statement suppress
 * the high-severity {@code host-ai-path-not-governed} gap, so the statement under-reports.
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
 * <p>It does not govern the tools and does not change the gate. It only refuses to pretend that an
 * ungoverned path is governed.
 *
 * MCP 已启用、却仍声明宿主没有一条不经治理引擎的 AI 路径时，拒绝启动。
 *
 * <p>MCP 服务端会把宿主的工具回调注册成工具：今天就是 {@code PersonService} 的八个 {@code ps_*} 方法，
 * 一次 {@code tools/call} 直接执行它们——不经 {@code GovernedExecutionEngine}、没有身份、没有确认、也不写审计行。
 * 覆盖声明里的 {@code keelbase.coverage.host-own-ai-path} 就是部署方「不存在这样一条路」的申报；服务端开着
 * 而它仍为 {@code false}，这份声明就会抑制 high 级的 {@code host-ai-path-not-governed} 缺口，即**少报**。
 *
 * <p>本守卫让这两件事不可能被**不小心**留在不一致的状态：它在单例装配结束时、Web 容器启动之前运行，
 * 配置不一致的部署在起服时即失败，而不是带着一份站不住的声明对外服务。
 *
 * <p><b>键缺失等于启用。</b>Spring AI 的 {@code McpServerProperties.enabled} 默认是 {@code true}，故一个删掉该键
 * 的部署仍会挂载服务端；本检查因此把缺失的 {@code spring.ai.mcp.server.enabled} 也当成启用。本部署自己的
 * {@code application.yaml} 写的是 {@code false}——只有这个值会让守卫保持沉默。
 *
 * <p>它不治理工具、也不改认证闸；它只拒绝把一条未受治理的路说成受治理。
 */
@Component
public class YudaoMcpGovernanceDeclarationGuard implements SmartInitializingSingleton {

    static final String MCP_SERVER_ENABLED = "spring.ai.mcp.server.enabled";
    static final String HOST_OWN_AI_PATH = "keelbase.coverage.host-own-ai-path";

    private final Environment environment;

    public YudaoMcpGovernanceDeclarationGuard(Environment environment) {
        this.environment = environment;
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
        throw new IllegalStateException(
                "MCP server is enabled (spring.ai.mcp.server.enabled is true, or the key is absent and "
                        + "Spring AI's default is true) while " + HOST_OWN_AI_PATH + " is not true. "
                        + "The MCP server exposes the host's tool callbacks on a path that does not pass "
                        + "through the governance engine, so the coverage statement would suppress the "
                        + "host-ai-path-not-governed gap. Keep the MCP server off, or declare "
                        + HOST_OWN_AI_PATH + "=true so the gap is reported.\n"
                        + "\n"
                        + "MCP 服务端已启用（spring.ai.mcp.server.enabled 为 true，或该键缺失而 Spring AI 默认启用），"
                        + "但 " + HOST_OWN_AI_PATH + " 不为 true。MCP 服务端会在一条不经治理引擎的路径上暴露宿主的"
                        + "工具回调，覆盖声明因此会抑制 host-ai-path-not-governed 缺口。请关闭 MCP 服务端，"
                        + "或声明 " + HOST_OWN_AI_PATH + "=true，让该缺口如实出现。");
    }
}
