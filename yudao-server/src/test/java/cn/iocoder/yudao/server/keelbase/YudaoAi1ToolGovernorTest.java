// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.runtime.audit.AuditService;
import cn.com.keelbase.runtime.engine.ExecutionOutcome;
import cn.com.keelbase.runtime.engine.GovernedExecutionEngine;
import cn.com.keelbase.runtime.governance.ConfirmationMode;
import cn.com.keelbase.runtime.governance.ConfirmationRequest;
import cn.com.keelbase.runtime.governance.ConfirmationStore;
import cn.com.keelbase.runtime.governance.GateDecision;
import cn.com.keelbase.runtime.governance.GovernancePolicyStore;
import cn.com.keelbase.runtime.governance.GovernanceService;
import cn.com.keelbase.runtime.identity.Principal;
import cn.com.keelbase.runtime.tool.AiTool;
import cn.com.keelbase.runtime.tool.ToolRegistry;
import cn.iocoder.yudao.module.ai1.harness.governance.Ai1GovernedTool;
import cn.iocoder.yudao.module.ai1.harness.governance.Ai1ToolKind;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The host seam: register as host-assembled tools, disable writes by default, hold an enabled MCP
 * write, execute everything else in the engine.
 *
 * <p>Each assertion closes a different way of passing vacuously: a read does not enter the deployment
 * catalogue (or every agent gets everyone's tools); a write is disabled at registration (or "blocked by
 * default" is just a sentence); an enabled MCP write is **held** with a token and never reaches the
 * engine's execute (or "waiting for a person" is just a sentence); a blocked or SKILL write still goes
 * to the engine (or the hold swallows the engine's own `blocked` and immediate branches); and execution
 * reaches the engine with the caller and session (or the audit row cannot name this turn).
 *
 * 宿主治理缝：注册成宿主装配的工具、写默认禁用、已放行的 MCP 写被扣下、其余一律落引擎。
 *
 * <p>每条断言各挡一种假绿：只读工具不进部署目录（否则每个 agent 都会拿到别人的工具）；写工具注册时被默认禁用
 * （否则「默认拦住」只是一句话）；已放行的 MCP 写被**扣下**、带一个 token、且到不了引擎的 execute（否则
 * 「等人」只是一句话）；被禁用或 SKILL 写照旧落引擎（否则扣下会把引擎自己的 blocked 与立即执行两条分支吞掉）；
 * 执行带着调用方与会话落到引擎（否则审计行归不了这一轮）。
 */
class YudaoAi1ToolGovernorTest {

    private final ToolRegistry tools = new ToolRegistry(List.of());
    private final GovernedExecutionEngine engine = mock(GovernedExecutionEngine.class);
    private final GovernancePolicyStore policy = mock(GovernancePolicyStore.class);
    private final GovernanceService governance = mock(GovernanceService.class);
    private final ConfirmationStore confirmations = mock(ConfirmationStore.class);
    private final AuditService audit = mock(AuditService.class);
    private final YudaoAdministrator administrators = mock(YudaoAdministrator.class);

    private final YudaoAi1ToolGovernor governor = new YudaoAi1ToolGovernor(
            tools, engine, policy, governance, confirmations, audit, administrators);

    @Test
    void readsAreRegisteredButNotInTheDeploymentCatalogue() {
        governor.registerAll(List.of(tool("mcp__server__search", Ai1ToolKind.MCP_READ)));

        assertEquals(List.of("mcp__server__search"), tools.all().stream().map(AiTool::name).toList());
        assertTrue(tools.catalogue().isEmpty(),
                "a host-assembled tool must not be offered to every agent as a deployment tool");
    }

    @Test
    void writesAreRegisteredDisabledByDefault() {
        governor.registerAll(List.of(tool("mcp__server__delete", Ai1ToolKind.MCP_WRITE)));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> captor = ArgumentCaptor.forClass(List.class);
        verify(policy).ensureDisabled(captor.capture());
        assertEquals(List.of("mcp__server__delete"), captor.getValue());
    }

    /**
     * An enabled MCP write does not run: the seam writes a confirmation row and answers the model the
     * same `pending_confirmation` the engine would, so the write waits for a person and the engine never
     * sees an execute.
     *
     * 已放行的 MCP 写**不执行**：本缝写一条确认行、给模型与引擎相同的 `pending_confirmation`，于是这次写
     * 等人，而引擎的 execute 根本看不到它。
     */
    @Test
    void anEnabledMcpWriteIsHeldInsteadOfRun() {
        when(administrators.isAdmin(7L)).thenReturn(false);
        when(governance.decide(any(), any(Principal.class))).thenReturn(GateDecision.ALLOW);
        when(confirmations.create(any(Principal.class), anyString(), anyString(), anyString(),
                anyString(), any())).thenReturn(pending("tok-1"));
        governor.registerAll(List.of(tool("mcp__server__send", Ai1ToolKind.MCP_WRITE)));
        Map<String, Object> args = Map.of("to", "ops@example.com");

        var outcome = governor.execute("mcp__server__send", args, 7L, 42L);

        assertEquals("pending_confirmation", outcome.outcome().status());
        assertEquals("tok-1", outcome.outcome().token());
        assertEquals("Waiting for a person to decide; it has not run yet.", outcome.forModel());
        verify(engine, never()).execute(any(), any(), any(Principal.class), any());
        ArgumentCaptor<String> argsJson = ArgumentCaptor.forClass(String.class);
        verify(confirmations).create(any(Principal.class), eq("mcp__server__send"),
                argsJson.capture(), eq("R2"), eq(ConfirmationMode.IMMEDIATE), eq("42"));
        assertTrue(argsJson.getValue().contains("ops@example.com"),
                "the approval row must carry the exact arguments a person decides on: " + argsJson.getValue());
        verify(audit).append(eq("tool_call"), eq("7"), eq("mcp__server__send pending confirmation"),
                eq(false), eq("pending"), eq("mcp__server__send"), eq("42"));
    }

    /**
     * A blocked call is the engine's answer, not the seam's: the row carries the engine's cause word
     * (`tool_enabled` by default) and the model is told it was blocked rather than held.
     *
     * 被拦下的调用是**引擎的**答复，不是本缝的：行上带引擎的成因词（默认 `tool_enabled`），模型被告知被拦住，
     * 而不是「在等人」。
     */
    @Test
    void aBlockedWriteStillReachesTheEngine() {
        when(administrators.isAdmin(7L)).thenReturn(false);
        when(governance.decide(any(), any(Principal.class))).thenReturn(GateDecision.BLOCK);
        when(engine.execute(any(), any(), any(Principal.class), any()))
                .thenReturn(new ExecutionOutcome("blocked", Map.of(), null, null, "blocked"));
        governor.registerAll(List.of(tool("mcp__server__send", Ai1ToolKind.MCP_WRITE)));

        var outcome = governor.execute("mcp__server__send", Map.of(), 7L, 42L);

        assertEquals("blocked", outcome.outcome().status());
        verify(engine).execute(eq("mcp__server__send"), eq(Map.of()), any(Principal.class), eq("42"));
        verify(confirmations, never()).create(any(), anyString(), anyString(), anyString(),
                anyString(), any());
    }

    /**
     * SKILL writes stay as they were: an enabled one runs immediately, because its body needs the turn
     * that proposed the call and a later decision has no such turn.
     *
     * SKILL 写维持原样：被放行即执行 —— 它的执行体需要**提出调用那一轮**，而之后才来的裁决没有那一轮。
     */
    @Test
    void aSkillWriteIsNotHeld() {
        when(administrators.isAdmin(7L)).thenReturn(false);
        when(governance.decide(any(), any(Principal.class))).thenReturn(GateDecision.ALLOW);
        when(engine.execute(any(), any(), any(Principal.class), any()))
                .thenReturn(new ExecutionOutcome("executed", "ok", null, null, null));
        governor.registerAll(List.of(tool("Bash", Ai1ToolKind.SKILL_WRITE)));

        var outcome = governor.execute("Bash", Map.of("command", "ls"), 7L, 42L);

        assertEquals("executed", outcome.outcome().status());
        assertEquals("ok", outcome.forModel(), "the model sees the result, not a wait");
        verify(engine).execute(eq("Bash"), any(), any(Principal.class), eq("42"));
        verify(confirmations, never()).create(any(), anyString(), anyString(), anyString(),
                anyString(), any());
    }

    @Test
    void executionReachesTheEngineWithCallerAndSession() {
        when(administrators.isAdmin(7L)).thenReturn(false);
        when(engine.execute(eq("mcp__server__search"), eq(Map.of()), any(Principal.class), eq("42")))
                .thenReturn(new ExecutionOutcome("executed", "ok", null, null, null));

        var outcome = governor.execute("mcp__server__search", Map.of(), 7L, 42L);

        assertEquals("ok", outcome.forModel());
        ArgumentCaptor<Principal> principal = ArgumentCaptor.forClass(Principal.class);
        verify(engine).execute(eq("mcp__server__search"), eq(Map.of()), principal.capture(), eq("42"));
        assertEquals("7", principal.getValue().userId());
        assertEquals(Principal.ROLE_USER, principal.getValue().role());
    }

    @Test
    void anAdministratorKeepsTheAdministratorRole() {
        when(administrators.isAdmin(7L)).thenReturn(true);
        when(engine.execute(any(), any(), any(Principal.class), any()))
                .thenReturn(new ExecutionOutcome("blocked", Map.of(), null, null, "blocked"));

        governor.execute("mcp__server__delete", Map.of(), 7L, null);

        ArgumentCaptor<Principal> principal = ArgumentCaptor.forClass(Principal.class);
        verify(engine).execute(any(), any(), principal.capture(), any());
        assertEquals(Principal.ROLE_ADMIN, principal.getValue().role());
    }

    private static ConfirmationRequest pending(String token) {
        ConfirmationRequest request = new ConfirmationRequest(token, "mcp__server__send", "{}", "7", "R2");
        request.setMode(ConfirmationMode.IMMEDIATE);
        assertNotNull(request.getToken());
        return request;
    }

    private static Ai1GovernedTool tool(String name, Ai1ToolKind kind) {
        return new Ai1GovernedTool(name, "test tool", kind, null, arguments -> "ok");
    }
}
