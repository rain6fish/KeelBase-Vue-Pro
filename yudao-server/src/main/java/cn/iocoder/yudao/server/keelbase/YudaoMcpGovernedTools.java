// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.runtime.engine.ExecutionOutcome;
import cn.com.keelbase.runtime.engine.GovernedExecutionEngine;
import cn.com.keelbase.runtime.identity.Principal;
import cn.com.keelbase.runtime.tool.AiTool;
import cn.com.keelbase.runtime.tool.ToolDeclaration;
import cn.com.keelbase.runtime.tool.ToolRegistry;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.ai.tool.method.PersonToolCallbacks;
import cn.iocoder.yudao.module.ai1.harness.governance.Ai1GovernedOutcome;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * <p>Route B: an MCP-enabled host publishes tools, but only tools that execute through the governance
 * engine. The surface is a {@link GovernedPublisher} whose every callback delegates to
 * {@link GovernedExecutionEngine}; the runtime guard accepts exactly this shape and keeps refusing
 * every other tool-bearing bean.
 *
 * <p><b>What is published, and what is not.</b> {@link #PUBLISHED} names the five read tools. The
 * three writes are deliberately absent: the chat path runs them at R2 with no confirmation token
 * (the in-memory store has no durable result id), so publishing them over MCP would make "an
 * administrator enabled it in the Policy Center" the only gate — a write with an audit row but no
 * human approval. That is a product ruling, not a wiring detail; until it is made, writes stay off
 * the MCP surface.
 *
 * <p><b>The name set is a fact, not a filter.</b> At assembly every published name must resolve to a
 * delegate and be one this host's {@link YudaoChatToolGovernor} actually registered. A name that is
 * listed but not owned fails startup instead of disappearing quietly: a publication list that does
 * not match the engine's registry is exactly the drift this class exists to prevent.
 *
 * <p><b>Read-only is structural, not a review habit.</b> At assembly every published name must also
 * resolve through {@link ToolRegistry#require(String)} to a read: risk level {@value #READ_RISK} and
 * no {@code resultType}. A write, or a result-bearing tool, in {@link #PUBLISHED} fails startup. The
 * MCP surface publishes reads only; writes run only on the host AI path.
 *
 * <p><b>Identity arrives per call.</b> The gate authenticates a super administrator and publishes the
 * subject through {@link YudaoMcpCaller}; the callback reads it when the call runs. An absent subject
 * becomes the runtime's no-identity sentinel, which the engine refuses — never the host directory's
 * owner.
 *
 * <p>路线 B：开 MCP 的宿主发布工具，但只发布经治理引擎执行的工具。发布面是一个
 * {@link GovernedPublisher}，它的每个回调都委托 {@link GovernedExecutionEngine}；运行期守卫只接受
 * 这一形状，其它工具型 bean 照拒。
 *
 * <p><b>发布什么、不发布什么。</b>{@link #PUBLISHED} 只列五个读工具。三个写工具刻意不在其中：聊天路径
 * 把写放在 R2、不发确认 token（内存表没有可持久化的结果 id），若在 MCP 上发布，唯一的闸就变成「管理员在
 * 策略中心放开了它」——一次有审计行、无人工批准的写。那是产品裁定，不是接线细节；在裁定之前，写不进
 * MCP 发布面。
 *
 * <p><b>名字集是事实，不是过滤器。</b>装配时每个发布名都必须解析到 delegate、且是本宿主的
 * {@link YudaoChatToolGovernor} 真正注册过的名字。列了却未注册的名字让启动失败，而不是悄悄消失：
 * 发布清单与引擎注册表不一致，正是本类要防的漂移。
 *
 * <p><b>只读是结构性的，不是评审习惯。</b>装配时每个发布名还必须经 {@link ToolRegistry#require(String)}
 * 解析为读：风险级 {@value #READ_RISK} 且无 {@code resultType}。{@link #PUBLISHED} 里出现写、或带结果的
 * 工具，就让启动失败。MCP 面只发布读；写只走宿主 AI 路径。
 *
 * <p><b>身份按调用到达。</b>闸认证超管并经 {@link YudaoMcpCaller} 发布主体；回调在调用运行时读取它。
 * 主体缺失即交给引擎无身份哨兵、由引擎拒绝——绝不回落成宿主名录里的所有者。
 */
@Configuration
public class YudaoMcpGovernedTools {

    /**
     * The read tools published over MCP, in declaration order. Writes are intentionally absent; see the
     * class comment. / 经 MCP 发布的读工具，按声明顺序。写刻意不在其中；理由见类注释。
     */
    static final List<String> PUBLISHED = List.of(
            "ps_get_person_by_id",
            "ps_get_all_persons",
            "ps_search_by_job_title",
            "ps_filter_by_sex",
            "ps_filter_by_age");

    /** The risk level a read carries in this deployment; anything else is not a read. / 本部署里读的风险级；别的都不是读。 */
    static final String READ_RISK = "R1";

    /**
     * The one published tool shape. Present whenever the MCP server is on — including when the key is
     * absent, because that is Spring AI's own default and the guard reads it the same way.
     * / 唯一可发布的工具形状。MCP 服务端开启时存在——键缺失也算开启，那是 Spring AI 自己的默认，守卫同样如此读。
     */
    @Bean
    @ConditionalOnProperty(name = "spring.ai.mcp.server.enabled",
            havingValue = "true", matchIfMissing = true)
    public GovernedPublisher mcpGovernedToolCallbacks(PersonToolCallbacks delegates,
                                                      YudaoChatToolGovernor governor,
                                                      GovernedExecutionEngine engine,
                                                      ToolRegistry tools) {
        return publish(PUBLISHED, delegates, governor, engine, tools);
    }

    /**
     * Builds the publication surface from an explicit name list, refusing every name that is not a
     * read. Kept as its own method so the keeper is falsifiable: a test publishes a write and must see
     * the refusal.
     *
     * 按显式名单构造发布面，拒绝任何非只读名字。单独成方法，好让 keeper 可被证伪：测试发布一个写，
     * 必须看到拒绝。
     */
    GovernedPublisher publish(List<String> published, PersonToolCallbacks delegates,
                              YudaoChatToolGovernor governor, GovernedExecutionEngine engine,
                              ToolRegistry tools) {
        Map<String, ToolCallback> callbacks = new LinkedHashMap<>();
        for (String name : published) {
            ToolCallback delegate = delegates.resolve(name);
            if (delegate == null || !governor.owns(name)) {
                throw new IllegalStateException(
                        "the MCP publication set names " + name + ", which this host has not registered "
                                + "through the governance engine. A listed but ungoverned name is refused "
                                + "rather than published.\n"
                                + "MCP 发布清单里的 " + name + " 未在本宿主经治理引擎注册。列了却未受治理的名字"
                                + "一律拒绝发布，而不是发布出去。");
            }
            AiTool registered;
            try {
                registered = tools.require(name);
            } catch (RuntimeException notResolvable) {
                registered = null;
            }
            requireReadOnly(name, registered, governor);
            callbacks.put(name, new GovernedCallback(name, delegate, engine));
        }
        return new GovernedProvider(callbacks);
    }

    /**
     * The read-only keeper: a published name must be a read, or assembly fails naming it. A read here
     * means all four hold: the registry resolves the name, the risk level is {@link #READ_RISK}, no
     * {@code resultType} is named, and neither the host's write set nor the runtime's governed-write
     * declaration calls it a write.
     *
     * 只读 keeper：发布名必须是读，否则装配失败并点名它。这里的「读」意味着四件事同时成立：注册表能解析、
     * 风险级是 {@link #READ_RISK}、没有 {@code resultType}、且宿主的写集合与运行时的受治理写声明都不把它
     * 声明为写。
     */
    static void requireReadOnly(String name, AiTool registered, YudaoChatToolGovernor governor) {
        if (registered == null) {
            throw new IllegalStateException(
                    "the MCP publication set names " + name + ", which this host owns but the governance "
                            + "registry no longer resolves. Publication must equal the engine's registration, "
                            + "so the name is refused rather than published.\n"
                            + "MCP 发布清单里的 " + name + " 由本宿主拥有，但治理注册表已解析不到它。发布面必须"
                            + "等于引擎的注册，故拒绝发布这个名字。");
        }
        String resultType = registered.resultType();
        boolean namesResult = resultType != null && !resultType.isBlank();
        boolean declaredWrite = governor.isWrite(name);
        boolean governedWrite = ToolDeclaration.isGovernedWrite(registered);
        boolean readRisk = READ_RISK.equals(registered.riskLevel());
        if (readRisk && !namesResult && !declaredWrite && !governedWrite) {
            return;
        }
        throw new IllegalStateException(
                "the MCP publication set names " + name + ", whose engine registration is not a read "
                        + "(riskLevel=" + registered.riskLevel() + ", resultType=" + resultType
                        + ", declaredWrite=" + declaredWrite + ", governedWrite=" + governedWrite
                        + "). The MCP surface publishes reads only; writes run only on the host AI path.\n"
                        + "MCP 发布清单里的 " + name + " 在引擎里不是读（riskLevel="
                        + registered.riskLevel() + "，resultType=" + resultType
                        + "，declaredWrite=" + declaredWrite + "，governedWrite=" + governedWrite
                        + "）。MCP 面只发布读；写只走宿主 AI 路径。");
    }

    /**
     * The published callbacks, built once; each call reads the caller for its own request.
     * / 发布出去的回调，只构造一次；每次调用读取自己那次请求的调用方。
     */
    private record GovernedProvider(Map<String, ToolCallback> callbacks) implements GovernedPublisher {

        @Override
        public ToolCallback[] getToolCallbacks() {
            return callbacks.values().toArray(ToolCallback[]::new);
        }
    }

    /**
     * One published tool: the delegate's own definition (so the client sees the schema it would have
     * seen before), and a call that goes to the engine with the request's caller.
     * / 一个已发布工具：保留 delegate 自己的定义（客户端看到的 schema 与从前一致），调用带着本次请求的
     * 调用方落进引擎。
     */
    private record GovernedCallback(String toolName, ToolCallback delegate,
                                    GovernedExecutionEngine engine) implements ToolCallback {

        /** The runtime's no-identity sentinel, the same value every governed host path uses. / 运行时的无身份哨兵，与宿主其它受治理路径同一个值。 */
        private static final String NO_IDENTITY = "0";
        /** What a non-JSON argument string answers, before the engine is asked. / 入参不是 JSON 时、问引擎之前的回答。 */
        private static final String INVALID_ARGUMENTS = "{\"status\":\"invalid_arguments\"}";

        @Override
        public ToolDefinition getToolDefinition() {
            return delegate.getToolDefinition();
        }

        @Override
        public String call(String toolInput) {
            Map<String, Object> arguments;
            if (toolInput == null || toolInput.isBlank()) {
                arguments = Map.of();
            } else {
                arguments = JsonUtils.parseMap(toolInput);
                if (arguments == null) {
                    return INVALID_ARGUMENTS;
                }
            }
            String subject = YudaoMcpCaller.current();
            // The gate admits only a super administrator, so every request-side subject on this surface
            // is one. An absent subject is a refusal, not a role: the engine owns that decision.
            // 闸只放行超管，故这条面上的每个请求侧主体都是超管。主体缺失是一次拒绝、不是一个角色：那个
            // 裁决属于引擎。
            Principal principal = subject == null || subject.isBlank()
                    ? new Principal(NO_IDENTITY, Principal.ROLE_USER)
                    : new Principal(subject, Principal.ROLE_ADMIN);
            ExecutionOutcome outcome = engine.execute(toolName, arguments, principal, null);
            return new Ai1GovernedOutcome(outcome).forModel();
        }
    }
}
