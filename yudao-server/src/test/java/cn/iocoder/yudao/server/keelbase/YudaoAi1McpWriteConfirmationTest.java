// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cn.com.keelbase.protocol.ConfirmationLifecycle;
import cn.com.keelbase.runtime.audit.AuditService;
import cn.com.keelbase.runtime.effect.SideEffectService;
import cn.com.keelbase.runtime.effect.WriteClaimService;
import cn.com.keelbase.runtime.engine.ExecutionOutcome;
import cn.com.keelbase.runtime.engine.GovernedExecutionEngine;
import cn.com.keelbase.runtime.governance.ConfirmationMode;
import cn.com.keelbase.runtime.governance.ConfirmationRequest;
import cn.com.keelbase.runtime.governance.ConfirmationStore;
import cn.com.keelbase.runtime.governance.ConfirmationWatchers;
import cn.com.keelbase.runtime.governance.GovernancePolicyStore;
import cn.com.keelbase.runtime.governance.GovernanceService;
import cn.com.keelbase.runtime.identity.Principal;
import cn.com.keelbase.runtime.tool.ToolRegistry;
import cn.com.keelbase.runtime.web.WireExceptionAdvice;
import cn.iocoder.yudao.module.ai1.harness.governance.Ai1GovernedTool;
import cn.iocoder.yudao.module.ai1.harness.governance.Ai1ToolKind;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

/**
 * BL-27 option A, the case the option paper asks for (§4-A): an external MCP write is **held**, and it
 * runs **exactly once** on approval — or not at all on a decline — with the decision's rows sharing one
 * execution id.
 *
 * <p>What is real here: the registry, the governance service, the engine, the adapter that carries the
 * MCP body, and the in-process fake MCP (a counter). What is a stand-in: the confirmation store's
 * persistence (an in-memory map behind the same methods), the side-effect ledger and the write claims
 * (an external tool declares no result type, so neither is reached), and the audit service, whose rows
 * are captured so the two-row claim can be read rather than asserted from prose.
 *
 * <p>Each assertion names a way the feature could be fake: the call runs before approval (counter), the
 * approval runs it twice (counter), a decline still runs it (counter), the two rows do not share an
 * execution id (the pairing a reader relies on), or the pending row did not carry the exact arguments
 * (what a person decides on).
 *
 * BL-27 选项 A 所要求的用例（§4-A）：外部 MCP 写被**扣下**，批准时**恰好执行一次**、拒绝时**零执行**，
 * 且裁决的行共用同一个执行 id。
 *
 * <p>这里是真的：注册表、治理服务、引擎、承载 MCP 执行体的适配器，以及进程内的假 MCP（一个计数器）。
 * 这里是替身：确认存储的持久化（同一组方法后面的内存表）、副作用台账与写占位（外部工具不声明结果类型，
 * 两者都不会被走到）、以及审计服务 —— 它的行被捕获下来，好让「两行」从读数里看出来，而不是从散文里断言。
 *
 * <p>每条断言各点名一种「看起来实现了」的假象：批准前就跑（计数器）、批准跑两次（计数器）、拒绝也跑
 * （计数器）、两行不共用一个执行 id（读者据以配对的东西）、或待决行没带**完整实参**（人据以裁决的东西）。
 */
class YudaoAi1McpWriteConfirmationTest {

    private static final String TOOL = "mcp__mail__send";

    private final ToolRegistry tools = new ToolRegistry(List.of());
    private final GovernancePolicyStore policy = mock(GovernancePolicyStore.class);
    private final GovernanceService governance = new GovernanceService(policy);
    private final ConfirmationStore confirmations = mock(ConfirmationStore.class);
    private final SideEffectService sideEffects = mock(SideEffectService.class);
    private final WriteClaimService claims = mock(WriteClaimService.class);
    private final AuditService audit = mock(AuditService.class);
    private final ConfirmationWatchers watchers = mock(ConfirmationWatchers.class);
    private final GovernedExecutionEngine engine = new GovernedExecutionEngine(
            tools, governance, confirmations, sideEffects, claims, audit, watchers);
    private final YudaoAdministrator administrators = mock(YudaoAdministrator.class);
    private final YudaoAi1ToolGovernor governor = new YudaoAi1ToolGovernor(
            tools, engine, policy, governance, confirmations, audit, administrators);

    /** The fake MCP server: one call is one increment. / 假 MCP 服务：一次调用记一次。 */
    private final AtomicInteger mcpCalls = new AtomicInteger();

    /** The confirmation store's persistence, as the engine and the seam use it. / 确认存储的持久化，按引擎与缝的用法。 */
    private final Map<String, ConfirmationRequest> rows = new LinkedHashMap<>();

    /** Every audit row the engine wrote, as (action, outcome, executionId). / 引擎写下的审计行。 */
    private final List<String[]> auditRows = new ArrayList<>();

    private void wire() {
        when(policy.overrideFor(anyString())).thenReturn(Map.of());
        when(policy.currentRevision()).thenReturn("rev-1");
        when(sideEffects.existingFor(any(), anyString(), anyString())).thenReturn(Optional.empty());
        when(confirmations.create(any(Principal.class), anyString(), anyString(), anyString(),
                anyString(), any())).thenAnswer(invocation -> create(invocation.getArgument(0),
                        invocation.getArgument(1), invocation.getArgument(2), invocation.getArgument(3),
                        invocation.getArgument(5)));
        when(confirmations.claim(anyString(), any(Principal.class), anyString()))
                .thenAnswer(invocation -> claim(invocation.getArgument(0), invocation.getArgument(2)));
        when(confirmations.claimExecution(anyString(), any(Instant.class), anyLong())).thenReturn(true);
        when(confirmations.save(any(ConfirmationRequest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(confirmations.find(anyString())).thenAnswer(invocation -> rows.get(invocation.getArgument(0)));
        // The engine writes the pending/declined rows through the seven-argument overload and the
        // decision/attempt/result rows through the nine-argument one; both are captured.
        //
        // 引擎用七参重载写待决/拒绝行，用九参重载写裁决/尝试/结果行；两种都捕获。
        when(audit.append(anyString(), anyString(), anyString(), anyBoolean(), anyString(),
                anyString(), any())).thenAnswer(invocation -> {
            auditRows.add(new String[]{invocation.getArgument(0), invocation.getArgument(4), null});
            return null;
        });
        when(audit.append(anyString(), anyString(), anyString(), anyBoolean(), anyString(),
                anyString(), any(), any(), any())).thenAnswer(invocation -> {
            auditRows.add(new String[]{invocation.getArgument(0), invocation.getArgument(4),
                    invocation.getArgument(8)});
            return null;
        });
    }

    @Test
    void anApprovedMcpWriteRunsOnceAndLeavesTwoRowsSharingOneExecution() {
        wire();
        governor.registerAll(List.of(sendTool()));
        Map<String, Object> args = Map.of("to", "ops@example.com", "subject", "hello");

        ExecutionOutcome held = governor.execute(TOOL, args, 7L, 42L).outcome();

        assertEquals("pending_confirmation", held.status());
        assertNotNull(held.token(), "a held write hands back the token its caller decides with");
        assertEquals(0, mcpCalls.get(), "nothing ran before a person answered");
        ConfirmationRequest pending = rows.get(held.token());
        assertTrue(pending.getArgsJson().contains("ops@example.com"),
                "the row carries the exact arguments a person decides on: " + pending.getArgsJson());

        ExecutionOutcome approved = engine.approve(held.token(), principal(7L));

        assertEquals("executed", approved.status());
        assertEquals(1, mcpCalls.get(), "approval runs the external call exactly once");
        List<String[]> approvedRows = rowsWithOutcome("approved");
        List<String[]> executedRows = rowsWithOutcome("executed");
        assertEquals(1, approvedRows.size(), "one tool_confirmation row: " + rows());
        assertEquals(1, executedRows.size(), "one tool_call row: " + rows());
        assertNotNull(approvedRows.get(0)[2], "the decision's row carries its execution id");
        assertEquals(approvedRows.get(0)[2], executedRows.get(0)[2],
                "the decision and the execution are one attempt, so they share one execution id");
    }

    @Test
    void aDeclinedMcpWriteRunsNothingAndLeavesADeclinedRowOnly() {
        wire();
        governor.registerAll(List.of(sendTool()));
        ExecutionOutcome held = governor.execute(TOOL, Map.of("to", "ops@example.com"), 7L, 42L).outcome();

        ExecutionOutcome declined = engine.decline(held.token(), principal(7L));

        assertEquals(ConfirmationLifecycle.DECLINED, declined.status());
        assertEquals(0, mcpCalls.get(), "a decline must never reach the external server");
        assertEquals(1, rowsWithOutcome("declined").size(), "the decline is recorded: " + rows());
        assertTrue(rowsWithOutcome("executed").isEmpty(), "nothing executed: " + rows());
        assertEquals(ConfirmationLifecycle.DECLINED, rows.get(held.token()).getStatus());
    }

    /**
     * Two held calls are two decisions, not one: each has its own token, and approving one does not
     * execute the other.
     *
     * 两次被扣下的调用是**两次**裁决、不是一次：各持自己的 token，批准第一笔不会连带执行第二笔。
     */
    @Test
    void eachHeldCallIsItsOwnDecision() {
        wire();
        governor.registerAll(List.of(sendTool()));
        ExecutionOutcome first = governor.execute(TOOL, Map.of("to", "a@example.com"), 7L, 42L).outcome();
        ExecutionOutcome second = governor.execute(TOOL, Map.of("to", "b@example.com"), 7L, 42L).outcome();
        assertNotEquals(first.token(), second.token());

        engine.approve(first.token(), principal(7L));

        assertEquals(1, mcpCalls.get(), "approving one hold runs that one call");
        assertEquals(ConfirmationLifecycle.PENDING, rows.get(second.token()).getStatus(),
                "the other hold is still waiting");
    }

    private Ai1GovernedTool sendTool() {
        return new Ai1GovernedTool(TOOL, "send mail", Ai1ToolKind.MCP_WRITE, null, arguments -> {
            mcpCalls.incrementAndGet();
            return "sent";
        });
    }

    /**
     * The approval half of a restart (D3): the engine re-resolves the tool by name, so a name the
     * process no longer holds is a **404**, and the runtime's own advice answers it with that status
     * and a sentence — never a 500. On the host's HTTP path `YudaoConfirmationToolPresenceGuard` now
     * answers 409 first, before the engine claims the row, so the row stays pending; this test keeps
     * the runtime's own answer as the fallback for any caller that reaches the engine directly.
     *
     * 重启之后的批准（D3）：引擎按名字重取工具，故本进程已没有的名字是 **404**，而运行时自己的 advice
     * 以该状态码加一句话作答 —— 绝不是 500。在宿主的 HTTP 路径上，`YudaoConfirmationToolPresenceGuard`
     * 现在会先答 409、在引擎认领之前挡下，故行仍留在 `pending`；本测试保留运行时自己的答复，作为任何直接
     * 走到引擎的调用方的兜底。
     */
    @Test
    void aNameTheProcessNoLongerHoldsIsANotFoundNotAFiveHundred() {
        ToolRegistry empty = new ToolRegistry(List.of());

        ResponseStatusException missing = assertThrows(ResponseStatusException.class,
                () -> empty.require(TOOL));
        assertEquals(HttpStatus.NOT_FOUND, missing.getStatusCode(), "an unknown name is a 404 by design");

        ResponseEntity<Map<String, Object>> answer =
                new WireExceptionAdvice().refused(missing);
        assertEquals(404, answer.getStatusCode().value(),
                "the advice answers the refusal as itself, so an approval of a vanished tool is not a 500");
        assertEquals(missing.getReason(), answer.getBody().get("message"),
                "the sentence a person reads is the one the registry wrote");
    }

    private ConfirmationRequest create(Principal principal, String toolName, String argsJson,
                                       String riskLevel, String conversationId) {
        ConfirmationRequest request =
                new ConfirmationRequest(UUID.randomUUID().toString(), toolName, argsJson,
                        principal.userId(), riskLevel);
        request.setMode(ConfirmationMode.IMMEDIATE);
        request.setConversationId(conversationId);
        rows.put(request.getToken(), request);
        return request;
    }

    private ConfirmationRequest claim(String token, String toStatus) {
        ConfirmationRequest request = rows.get(token);
        request.setStatus(toStatus);
        return request;
    }

    private List<String[]> rowsWithOutcome(String outcome) {
        return auditRows.stream().filter(row -> outcome.equals(row[1])).toList();
    }

    private String rows() {
        return auditRows.stream().map(row -> row[0] + "/" + row[1] + "/" + row[2]).toList().toString();
    }

    private static Principal principal(Long caller) {
        return new Principal(String.valueOf(caller), Principal.ROLE_USER);
    }
}
