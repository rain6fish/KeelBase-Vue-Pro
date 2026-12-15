// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cn.com.keelbase.protocol.ConfirmationLifecycle;
import cn.com.keelbase.runtime.governance.ConfirmationMode;
import cn.com.keelbase.runtime.governance.ConfirmationRequest;
import cn.com.keelbase.runtime.governance.ConfirmationStore;
import cn.com.keelbase.runtime.identity.CurrentPrincipal;
import cn.com.keelbase.runtime.identity.Principal;
import cn.com.keelbase.runtime.tool.ToolRegistry;
import cn.iocoder.yudao.module.ai1.harness.governance.Ai1GovernedTool;
import cn.iocoder.yudao.module.ai1.harness.governance.Ai1ToolKind;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.server.ResponseStatusException;

/**
 * The approval pre-check: a token whose tool this process no longer holds is refused with 409 **before**
 * the engine claims the row, so the row stays pending; a decline, an unknown token, a registered tool
 * and a caller who may not decide all pass through to the runtime.
 *
 * <p>Each case names a way the guard could be wrong: refusing a decline (the row could never be
 * withdrawn), refusing before the runtime's own 403 (another operator's token leaks as a 409), or
 * claiming a body it cannot read (a malformed decision would lose the runtime's 400).
 *
 * 批准前置检查：本进程已不再持有的工具，其 token 在引擎认领之前被 **409** 拒绝，故行留在 `pending`；
 * 拒绝、未知 token、已注册工具、以及无权裁决的调用方一律交给运行时。
 *
 * <p>每条用例各点名一种错法：挡下拒绝（那一行就再也撤不掉）、抢在运行时自己的 403 之前作答（别人的 token
 * 以 409 泄露）、或认领一个读不出的请求体（格式错误就丢掉运行时的 400）。
 */
class YudaoConfirmationToolPresenceGuardTest {

    private static final String TOKEN = "tok-1";
    private static final String TOOL = "mcp__mail__send";

    private final ToolRegistry tools = new ToolRegistry(List.of());
    private final ConfirmationStore confirmations = mock(ConfirmationStore.class);
    private final CurrentPrincipal principals = mock(CurrentPrincipal.class);
    private final YudaoConfirmationToolPresenceGuard guard =
            new YudaoConfirmationToolPresenceGuard(confirmations, tools, principals);

    @Test
    void approvingAMissingToolIsAConflictBeforeTheRowIsClaimed() throws Exception {
        when(confirmations.find(TOKEN)).thenReturn(row(ConfirmationMode.IMMEDIATE, "7"));
        when(principals.current()).thenReturn(new Principal("7", Principal.ROLE_USER));

        ResponseStatusException refused = assertThrows(ResponseStatusException.class,
                () -> guard.preHandle(decide(TOKEN, "approve"), new MockHttpServletResponse(), new Object()));

        assertEquals(HttpStatus.CONFLICT, refused.getStatusCode());
        assertTrue(refused.getReason().contains(TOOL),
                "the sentence names the tool that cannot run: " + refused.getReason());
    }

    @Test
    void decliningAMissingToolStillReachesTheRuntime() throws Exception {
        when(confirmations.find(TOKEN)).thenReturn(row(ConfirmationMode.IMMEDIATE, "7"));
        when(principals.current()).thenReturn(new Principal("7", Principal.ROLE_USER));

        assertTrue(guard.preHandle(decide(TOKEN, "decline"), new MockHttpServletResponse(), new Object()),
                "withdrawing a request needs no executor");
    }

    @Test
    void aRegisteredToolPassesThrough() throws Exception {
        tools.register(new Ai1ExternalToolAdapter(
                new Ai1GovernedTool(TOOL, "send", Ai1ToolKind.MCP_WRITE, null, arguments -> "ok"), "R2"));
        when(confirmations.find(TOKEN)).thenReturn(row(ConfirmationMode.IMMEDIATE, "7"));
        when(principals.current()).thenReturn(new Principal("7", Principal.ROLE_USER));

        assertTrue(guard.preHandle(decide(TOKEN, "approve"), new MockHttpServletResponse(), new Object()));
    }

    @Test
    void anUnknownTokenIsTheRuntimesAnswer() throws Exception {
        when(confirmations.find(TOKEN)).thenReturn(null);

        assertTrue(guard.preHandle(decide(TOKEN, "approve"), new MockHttpServletResponse(), new Object()));
    }

    @Test
    void anotherOperatorsApprovalIsLeftToTheRuntimesRefusal() throws Exception {
        when(confirmations.find(TOKEN)).thenReturn(row(ConfirmationMode.IMMEDIATE, "7"));
        when(principals.current()).thenReturn(new Principal("8", Principal.ROLE_USER));

        assertTrue(guard.preHandle(decide(TOKEN, "approve"), new MockHttpServletResponse(), new Object()),
                "this guard must not turn another operator's 403 into a 409");
    }

    @Test
    void anApprovalRowNeedsAManager() throws Exception {
        when(confirmations.find(TOKEN)).thenReturn(row(ConfirmationMode.APPROVAL, "7"));
        when(principals.current()).thenReturn(new Principal("7", Principal.ROLE_USER));

        assertTrue(guard.preHandle(decide(TOKEN, "approve"), new MockHttpServletResponse(), new Object()),
                "a non-manager is refused by the runtime, not pre-empted here");

        when(principals.current()).thenReturn(new Principal("9", Principal.ROLE_ADMIN));
        assertThrows(ResponseStatusException.class,
                () -> guard.preHandle(decide(TOKEN, "approve"), new MockHttpServletResponse(), new Object()));
    }

    @Test
    void theInBandApproveAndTheApproverRouteCarryTheSameToken() throws Exception {
        when(confirmations.find(TOKEN)).thenReturn(row(ConfirmationMode.IMMEDIATE, "7"));
        when(principals.current()).thenReturn(new Principal("7", Principal.ROLE_USER));

        assertThrows(ResponseStatusException.class, () -> guard.preHandle(
                decide(TOKEN, "approve", "/ai/confirmations/" + TOKEN), new MockHttpServletResponse(),
                new Object()));
        assertThrows(ResponseStatusException.class, () -> guard.preHandle(
                decide(TOKEN, "approve", "/ai/confirmations/" + TOKEN + "/approve-by"),
                new MockHttpServletResponse(), new Object()));
    }

    @Test
    void aGetOrAMalformedBodyIsLeftToTheRuntime() throws Exception {
        when(confirmations.find(TOKEN)).thenReturn(row(ConfirmationMode.IMMEDIATE, "7"));
        when(principals.current()).thenReturn(new Principal("7", Principal.ROLE_USER));
        MockHttpServletRequest get = new MockHttpServletRequest("GET", "/ai/my/confirmations/" + TOKEN + "/decide");

        assertTrue(guard.preHandle(get, new MockHttpServletResponse(), new Object()));

        MockHttpServletRequest noDecision = decide(TOKEN, null);
        assertTrue(guard.preHandle(noDecision, new MockHttpServletResponse(), new Object()));
    }

    @Test
    void aContextPathIsStrippedBeforeTheTokenIsRead() throws Exception {
        when(confirmations.find(TOKEN)).thenReturn(row(ConfirmationMode.IMMEDIATE, "7"));
        when(principals.current()).thenReturn(new Principal("7", Principal.ROLE_USER));
        MockHttpServletRequest request = decide(TOKEN, "approve");
        request.setContextPath("/host");
        request.setRequestURI("/host/ai/my/confirmations/" + TOKEN + "/decide");

        assertThrows(ResponseStatusException.class,
                () -> guard.preHandle(request, new MockHttpServletResponse(), new Object()));
    }

    private static MockHttpServletRequest decide(String token, String decision) {
        return decide(token, decision, "/ai/my/confirmations/" + token + "/decide");
    }

    private static MockHttpServletRequest decide(String token, String decision, String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", uri);
        request.setContentType("application/json");
        request.setContent((decision == null ? "{}" : "{\"decision\":\"" + decision + "\"}")
                .getBytes(StandardCharsets.UTF_8));
        return request;
    }

    private static ConfirmationRequest row(String mode, String operatorId) {
        ConfirmationRequest request = new ConfirmationRequest(TOKEN, TOOL, "{}", operatorId, "R2");
        request.setMode(mode);
        request.setStatus(ConfirmationLifecycle.PENDING);
        return request;
    }
}
