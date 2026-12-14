// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.protocol.CanonicalJson;
import cn.com.keelbase.runtime.audit.AuditService;
import cn.com.keelbase.runtime.engine.ExecutionOutcome;
import cn.com.keelbase.runtime.engine.GovernedExecutionEngine;
import cn.com.keelbase.runtime.governance.ConfirmationMode;
import cn.com.keelbase.runtime.governance.ConfirmationStore;
import cn.com.keelbase.runtime.governance.GateDecision;
import cn.com.keelbase.runtime.governance.GovernancePolicyStore;
import cn.com.keelbase.runtime.governance.GovernanceService;
import cn.com.keelbase.runtime.identity.Principal;
import cn.com.keelbase.runtime.tool.ToolRegistry;
import cn.iocoder.yudao.module.ai1.harness.governance.Ai1GovernedOutcome;
import cn.iocoder.yudao.module.ai1.harness.governance.Ai1GovernedTool;
import cn.iocoder.yudao.module.ai1.harness.governance.Ai1ToolGovernor;
import cn.iocoder.yudao.module.ai1.harness.governance.Ai1ToolKind;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * The host's implementation of ai1's governance seam: register external tools as host-assembled tools,
 * and make every call land in the engine.
 *
 * <p><b>Reads and MCP writes.</b> A read (MCP `readOnlyHint`, Glob/Grep/ListDirectory, RAG retrieval)
 * declares R1 and runs immediately with an audit row. An external write declares R2 and, **at
 * registration**, gets an `enabled:false` policy entry — blocked by default. Once an administrator
 * enables it, an **MCP** write is not run: this seam holds it, writing a confirmation row that the
 * caller or an administrator answers in the Action Center, and the engine runs it (once) on approval.
 * A **SKILL** write stays as it was — R2, disabled by default, immediate once enabled, with no
 * confirmation — because its body resolves a delegate from the turn that proposed the call, and a
 * decision answered later has no such turn.
 *
 * <p><b>Why the hold lives here rather than in a risk level.</b> The runtime refuses to register a
 * governed write (`R3`/`R4`/`R5`) that names no `resultType`, and an external tool has no business
 * result id to name: promoting these tools to R3 would have the registry refuse them, so the tool
 * would not exist for the model at all. The engine's gate for an R2 tool reads the policy, so the
 * host holds the call at the seam it owns — the same place the `enabled:false` default is written —
 * and the confirmation, its single execution, its audit rows and its offline window are the engine's.
 *
 * <p><b>Why they stay registered.</b> The engine resolves a tool by name, the policy store validates by
 * name, the inventory lists the registry — and an enabled tool must be executable later, when the
 * confirmation is answered. Registration is therefore **durable** for the process lifetime, not scoped
 * to one turn; that is also what lets an approved MCP call run after the turn that proposed it.
 *
 * <p><b>It is not a bean that hands tools to Spring AI.</b> It hands them to the engine; the path to
 * the model is still the callbacks `Ai1McpToolFactory` / `Ai1SkillToolFactory` build — `D42` refuses a
 * bean method whose declared return type is `ToolCallback`.
 *
 * 宿主对 ai1 治理缝的实现：把外部工具注册成宿主装配的工具，并让每次调用落进引擎。
 *
 * <p><b>只读与 MCP 写。</b>只读工具（MCP `readOnlyHint`、Glob/Grep/ListDirectory、RAG 检索）声明 R1，
 * 调用即执行并留下审计行。外部写声明 R2，并在**注册时**以 `enabled:false` 落一条策略——默认被引擎挡住。
 * 管理员放开之后，**MCP** 写不会直接执行：本缝把它**扣下**，写一条确认行，由调用方或管理员在行动中心裁决，
 * 引擎在批准时**执行一次**。**SKILL** 写维持原样——R2、默认禁用、放开即执行、无确认——因为它的执行体从
 * **提出这次调用的那一轮**取 delegate，而之后才作出的裁决没有那一轮。
 *
 * <p><b>为什么「扣下」住在这里、而不是一个风险级。</b>运行时会**拒绝注册**一个没有点名 `resultType`
 * 的受治理写（`R3`/`R4`/`R5`），而外部工具没有可点名的业务结果 id：把它们提成 R3 只会让注册表拒收
 * （模型每次调用拿到 500，而不是一次确认）。R2 工具的闸读**策略**，故宿主在自己拥有的这条缝上扣下这次调用
 * —— 与写 `enabled:false` 默认值是同一个地方 —— 而确认行、它只执行一次、它的审计行与离线窗口都归引擎。
 *
 * <p><b>为什么它们必须留在注册表里。</b>引擎按名字取工具，策略库按名字校验，清单按注册表列——而一个被
 * 放开的工具，在确认被回答的那一刻必须**还能执行**。故注册是**持久的**（进程生命周期内），不是「这一轮
 * 用完就扔」；也正是这一点让被批准的 MCP 调用在提出它的那一轮之后仍能执行。
 *
 * <p><b>它不是一个交工具给 Spring AI 的 bean。</b>它交给引擎，工具给模型的那条路仍是 `Ai1McpToolFactory` /
 * `Ai1SkillToolFactory` 造的回调——`D42` 拒的是「声明返回类型就是 `ToolCallback` 的 bean 方法」。
 */
@Component
public class YudaoAi1ToolGovernor implements Ai1ToolGovernor {

    /** The same "no identity" sentinel the local tool face uses. / 与本地工具面同一个「没有身份」哨兵。 */
    private static final String NO_IDENTITY = "0";
    private static final String READ = "R1";
    private static final String WRITE = "R2";

    private final ToolRegistry tools;
    private final GovernedExecutionEngine engine;
    private final GovernancePolicyStore policy;
    private final GovernanceService governance;
    private final ConfirmationStore confirmations;
    private final AuditService audit;
    private final YudaoAdministrator administrators;
    /**
     * The MCP writes this seam registered, held for a person once the gate allows them. A set rather
     * than a lookup on every call: the decision is taken before the engine sees the call, and it must
     * name exactly the tools this seam owns (a deployment tool under the same name keeps its own gate).
     * Concurrent, because registration happens on the assembling thread while calls run on the model's
     * — the same two threads the caller and session already travel between.
     *
     * 本缝注册的 MCP 写；闸放行后它们要被扣下来等人。用集合而不是每次调用去查：这个决定发生在引擎看到
     * 这次调用**之前**，而且必须恰好点名**本缝拥有**的工具（同名部署工具仍按它自己的闸走）。用并发集合，
     * 因为注册发生在**装配**线程、而调用发生在**模型**线程 —— 与调用方、会话已经在走的是同样两条线程。
     */
    private final Set<String> held = ConcurrentHashMap.newKeySet();

    public YudaoAi1ToolGovernor(ToolRegistry tools, GovernedExecutionEngine engine,
                                GovernancePolicyStore policy, GovernanceService governance,
                                ConfirmationStore confirmations, AuditService audit,
                                YudaoAdministrator administrators) {
        this.tools = tools;
        this.engine = engine;
        this.policy = policy;
        this.governance = governance;
        this.confirmations = confirmations;
        this.audit = audit;
        this.administrators = administrators;
    }

    @Override
    public synchronized void registerAll(List<Ai1GovernedTool> governed) {
        if (governed == null || governed.isEmpty()) {
            return;
        }
        List<String> writes = new ArrayList<>();
        for (Ai1GovernedTool tool : governed) {
            boolean mine = !tools.contains(tool.name());
            if (mine) {
                tools.register(new Ai1ExternalToolAdapter(tool, tool.kind().readsOnly() ? READ : WRITE),
                        ToolRegistry.Origin.HOST_ASSEMBLED);
            }
            // A tool the deployment already owns was refused registration; it is the deployment's and
            // the deployment's gate applies, so there is no external default to add.
            //
            // 部署已经拥有的工具会被拒绝注册；它归部署、按部署的闸走，故不需要为它补外部默认值。
            if (!tool.kind().readsOnly() && tools.contains(tool.name())) {
                writes.add(tool.name());
            }
            if (mine && tool.kind() == Ai1ToolKind.MCP_WRITE) {
                held.add(tool.name());
            }
        }
        if (!writes.isEmpty()) {
            policy.ensureDisabled(writes);
        }
    }

    @Override
    public Ai1GovernedOutcome execute(String name, Map<String, Object> args, Long caller, Long sessionId) {
        Map<String, Object> arguments = args == null ? Map.of() : args;
        Principal principal = principal(caller);
        String conversationId = sessionId == null ? null : String.valueOf(sessionId);
        if (held.contains(name) && allows(name, principal)) {
            return hold(name, arguments, principal, conversationId);
        }
        return new Ai1GovernedOutcome(engine.execute(name, arguments, principal, conversationId));
    }

    /**
     * Whether the gate would let this call run right now — asked, not assumed: a disabled tool (the
     * default) is still the engine's `blocked`, and a policy that names `confirm` or `approval` keeps
     * the engine's own branch. Only the plain "allowed" answer is turned into a hold here.
     *
     * 闸**现在**会不会放行这次调用——是问出来的，不是假定：被禁用的工具（默认）仍由引擎答 `blocked`，
     * 策略点名 `confirm` 或 `approval` 时仍走引擎自己的分支。只有「放行」这一个答案在这里被换成一次扣下。
     */
    private boolean allows(String name, Principal principal) {
        return governance.decide(tools.require(name), principal) == GateDecision.ALLOW;
    }

    /**
     * Hold an allowed MCP write for a person: a confirmation row, the pending audit row the engine's
     * own confirm branch would have written, and the model-facing "waiting" verdict. The write runs
     * when the row is approved — once, because that is the engine's claim — and not at all when it is
     * declined.
     *
     * 把一个已放行的 MCP 写扣下等人：一条确认行、引擎自己的 confirm 分支本会写的那行待决审计，以及
     * 给模型的「在等人」裁决。行被批准时写执行一次（只一次，由引擎的认领保证），被拒绝时完全不执行。
     */
    private Ai1GovernedOutcome hold(String name, Map<String, Object> arguments, Principal principal,
                                    String conversationId) {
        String riskLevel = tools.require(name).riskLevel();
        var request = confirmations.create(principal, name, CanonicalJson.json(arguments), riskLevel,
                ConfirmationMode.IMMEDIATE, conversationId);
        audit.append("tool_call", principal.userId(), name + " pending confirmation", false, "pending",
                name, conversationId);
        return new Ai1GovernedOutcome(
                new ExecutionOutcome("pending_confirmation", null, request.getToken(), null, null));
    }

    /**
     * Who the engine should treat as acting — the host's directory decides whether the caller is an
     * administrator, never the caller.
     *
     * 引擎该把谁当成行动者——是不是管理员由**宿主的名录**回答，从不由调用方自述。
     */
    private Principal principal(Long caller) {
        if (caller == null) {
            return new Principal(NO_IDENTITY, Principal.ROLE_USER);
        }
        return new Principal(String.valueOf(caller),
                administrators.isAdmin(caller) ? Principal.ROLE_ADMIN : Principal.ROLE_USER);
    }
}
