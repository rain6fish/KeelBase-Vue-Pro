// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cn.com.keelbase.runtime.identity.AuthenticatedSubject;
import cn.com.keelbase.runtime.security.CallerAuthenticator;
import cn.iocoder.yudao.framework.common.biz.system.permission.PermissionCommonApi;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.common.util.servlet.ServletUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.system.enums.permission.RoleCodeEnum;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.DelegatingServletInputStream;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.JsonNode;

/**
 * <p>The negative case is the point: a request that proves nothing stops at the gate, never reaches the
 * MCP handler, and hears a real HTTP 401 in the host's envelope. The boundary checks (scheme, emptiness,
 * length, a query-parameter token) are refused <b>before</b> the token store is asked, so a malformed
 * header cannot become a lookup. A valid administrator is the positive control that the gate is not a
 * blanket deny; a malformed JSON-RPC body is the control that the gate is not a blanket pass-through;
 * and the disabled server is the control that the default-off state did not change.
 *
 * <p>A console login is not an administrator. These tests also pin the role criterion: the same token
 * namespace admits an ordinary console user, so the gate must ask the host's permission table and
 * refuse when the super-administrator role is absent, unreadable, or the subject cannot name a user.
 *
 * <p><b>These tests can go red.</b> If the gate stopped checking the caller, the unauthenticated cases
 * would see the chain run; if the role check were dropped, the ordinary-console-user case would reach
 * the tools; if the body checks were dropped, the malformed-body cases would reach the transport. Each
 * assertion names the property that would have to break.
 *
 * <p>反向用例才是本类的重点：证明不了任何东西的请求停在闸上、从不抵达 MCP 处理器，并收到宿主信封里的真
 * HTTP 401。边界校验（协议、空值、长度、只以查询参数送来）都在**查令牌库之前**拒掉，故畸形头不会变成一次
 * 查库。有效管理员是「本闸并非一律拒绝」的正向对照；畸形 JSON-RPC 正文是「本闸并非一律放行」的对照；
 * 服务端关闭则是「默认关的现状没有改变」的对照。
 *
 * <p>**控制台登录不等于管理员。**这些测试同时钉住角色判据：同一个令牌命名空间会放行普通控制台用户，故闸必须
 * 向宿主权限表提问，超管角色缺席、读不出来、或主体指不出用户时一律拒。
 *
 * <p><b>这些测试是可以变红的。</b>若闸不再检查调用方，未认证的用例会看到链路被执行；若角色判据被去掉，
 * 普通控制台用户的用例会抵达工具；若正文校验被去掉，畸形正文的用例会到达传输层。每条断言都点名了必须先坏掉
 * 的那个性质。
 */
class YudaoMcpAuthGateTest {

    private static final Set<String> MCP_PATHS = Set.of("/sse", "/mcp/message", "/mcp");
    private static final Set<String> BODY_PATHS = Set.of("/mcp/message", "/mcp");
    private static final String HEADER = "Authorization";

    private CallerAuthenticator authenticator;
    private PermissionCommonApi permissions;

    @BeforeEach
    void setUp() {
        authenticator = mock(CallerAuthenticator.class);
        permissions = mock(PermissionCommonApi.class);
    }

    private YudaoMcpAuthGate gate(boolean enabled) {
        return new YudaoMcpAuthGate(enabled, HEADER, MCP_PATHS, BODY_PATHS, authenticator, permissions);
    }

    private static MockHttpServletRequest get(String path) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("GET");
        request.setRequestURI(path);
        return request;
    }

    private static MockHttpServletRequest post(String path, String body) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI(path);
        request.setContentType("application/json");
        request.setContent(body.getBytes(UTF_8));
        return request;
    }

    private void authenticated() {
        when(authenticator.authenticate(any()))
                .thenReturn(new AuthenticatedSubject("1", null));
        aSuperAdministrator(1L);
    }

    private void aSuperAdministrator(long userId) {
        when(permissions.hasAnyRoles(userId, RoleCodeEnum.SUPER_ADMIN.getCode())).thenReturn(true);
    }

    private static int codeOf(MockHttpServletResponse response) throws Exception {
        JsonNode envelope = JsonUtils.parseTree(response.getContentAsString());
        return envelope.get("code").asInt();
    }

    @Test
    void anUnmountedServerLeavesEveryRequestAlone() throws Exception {
        MockHttpServletRequest request = post("/mcp", "anything");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(false).doFilter(request, response, (req, res) -> reached.set(true));

        assertTrue(reached.get());
        verifyNoInteractions(authenticator);
        verifyNoInteractions(permissions);
        assertEquals(200, response.getStatus());
    }

    @Test
    void aRequestWithoutABearerTokenGetsAReal401AndNeverReachesTheHandler() throws Exception {
        MockHttpServletRequest request = get("/mcp");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertFalse(reached.get());
        assertEquals(401, response.getStatus());
        assertTrue(response.getHeader("WWW-Authenticate").contains("Bearer"));
        assertEquals(401, codeOf(response), "the host's own envelope, not a bare status");
        // Shape refused before the token store: no lookup happens for a header that proves nothing.
        // 形状不合格先拒，令牌库一次都不查。
        verifyNoInteractions(authenticator);
    }

    @Test
    void aNonBearerSchemeIsRefusedWithoutAskingTheTokenStore() throws Exception {
        MockHttpServletRequest request = get("/mcp");
        request.addHeader(HEADER, "Basic dXNlcjpwYXNz");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertFalse(reached.get());
        assertEquals(401, response.getStatus());
        verifyNoInteractions(authenticator);
    }

    @Test
    void anEmptyBearerTokenIsRefused() throws Exception {
        MockHttpServletRequest request = get("/mcp");
        request.addHeader(HEADER, "Bearer    ");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertFalse(reached.get());
        assertEquals(401, response.getStatus());
        verifyNoInteractions(authenticator);
    }

    @Test
    void anOverlongTokenIsRefusedWithoutAskingTheTokenStore() throws Exception {
        MockHttpServletRequest request = get("/mcp");
        request.addHeader(HEADER, "Bearer " + "a".repeat(YudaoMcpAuthGate.MAX_TOKEN_LENGTH + 1));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertFalse(reached.get());
        assertEquals(401, response.getStatus());
        verifyNoInteractions(authenticator);
    }

    @Test
    void aTokenSentOnlyAsAQueryParameterDoesNotStandInForTheHeader() throws Exception {
        MockHttpServletRequest request = get("/mcp");
        request.setParameter("token", "a-valid-looking-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertFalse(reached.get());
        assertEquals(401, response.getStatus());
        verifyNoInteractions(authenticator);
    }

    @Test
    void anUnknownTokenIsRefusedWithAReal401() throws Exception {
        MockHttpServletRequest request = get("/mcp");
        request.addHeader(HEADER, "Bearer unknown-token");
        when(authenticator.authenticate(request)).thenReturn(null);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertFalse(reached.get());
        assertEquals(401, response.getStatus());
        assertEquals(401, codeOf(response));
        assertTrue(response.getContentAsString().contains("does not name an administrator"));
        // A token nobody vouches for is not even a role question: the permission table is not read.
        // 没人担保的令牌连角色问题都还不是：权限表一次都不查。
        verifyNoInteractions(permissions);
    }

    @Test
    void anAdministratorIsLetThrough() throws Exception {
        MockHttpServletRequest request = post("/mcp", "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}");
        request.addHeader(HEADER, "Bearer admin-token");
        authenticated();
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertTrue(reached.get());
        assertEquals(200, response.getStatus());
    }

    /**
     * The gap this change closes: a console login is a valid token namespace, so a user whose only
     * role is {@code common} used to reach the tools. The gate must now ask the host's permission
     * table and refuse when the answer is no. If the role check were dropped, this test would see the
     * chain run — that is the regression it pins.
     *
     * 本次修复补上的缺口：控制台登录属于合法令牌命名空间，故只持 {@code common} 的用户过去可以抵达工具。
     * 本闸现在必须向宿主权限表提问，答否就拒。若角色判据被去掉，这个用例会看到链路被执行——这正是它钉住的
     * 回归。
     */
    @Test
    void anOrdinaryConsoleUserWithoutTheSuperAdministratorRoleIsRefused() throws Exception {
        MockHttpServletRequest request = post("/mcp", "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}");
        request.addHeader(HEADER, "Bearer alex-token");
        when(authenticator.authenticate(any())).thenReturn(new AuthenticatedSubject("9003", null));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertFalse(reached.get(), "a console user without super_admin must not reach the tools");
        assertEquals(401, response.getStatus());
        assertEquals(401, codeOf(response));
        assertTrue(response.getContentAsString().contains("does not name a super administrator"));
        verify(permissions).hasAnyRoles(9003L, RoleCodeEnum.SUPER_ADMIN.getCode());
    }

    @Test
    void aRoleReadThatFailsIsRefusedRatherThanAdmitted() throws Exception {
        MockHttpServletRequest request = get("/mcp");
        request.addHeader(HEADER, "Bearer admin-token");
        when(authenticator.authenticate(any())).thenReturn(new AuthenticatedSubject("1", null));
        when(permissions.hasAnyRoles(1L, RoleCodeEnum.SUPER_ADMIN.getCode()))
                .thenThrow(new IllegalStateException("the permission table is unreachable"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertFalse(reached.get(), "a check that could not run is not a grant");
        assertEquals(401, response.getStatus());
    }

    @Test
    void aSubjectThatIsNotAnAdministratorIdIsRefusedWithoutARoleRead() throws Exception {
        MockHttpServletRequest request = get("/mcp");
        request.addHeader(HEADER, "Bearer strange-token");
        when(authenticator.authenticate(any())).thenReturn(new AuthenticatedSubject("not-an-id", null));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertFalse(reached.get());
        assertEquals(401, response.getStatus());
        verify(permissions, never()).hasAnyRoles(anyLong(), anyString());
    }

    @Test
    void theRoleReadRunsUnderTheTenantTheRequestNames() throws Exception {
        MockHttpServletRequest request = get("/mcp");
        request.addHeader(HEADER, "Bearer admin-token");
        request.addHeader("tenant-id", "42");
        when(authenticator.authenticate(any())).thenReturn(new AuthenticatedSubject("7", null));
        AtomicReference<Long> tenantDuringRead = new AtomicReference<>();
        when(permissions.hasAnyRoles(7L, RoleCodeEnum.SUPER_ADMIN.getCode())).thenAnswer(invocation -> {
            tenantDuringRead.set(TenantContextHolder.getTenantId());
            return true;
        });
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, new MockHttpServletResponse(), (req, res) -> reached.set(true));

        assertTrue(reached.get());
        assertEquals(42L, tenantDuringRead.get(),
                "the permission read needs the tenant the host itself would have set");
        assertNull(TenantContextHolder.getTenantId(), "the gate restores the context it borrowed");
    }

    @Test
    void aNonMcpPathIsNotTouchedEvenWhenTheGateIsOn() throws Exception {
        MockHttpServletRequest request = get("/admin-api/system/user/page");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertTrue(reached.get());
        verifyNoInteractions(authenticator);
    }

    @Test
    void aCorsPreflightIsNotAnMcpCall() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("OPTIONS");
        request.setRequestURI("/mcp");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertTrue(reached.get());
        verifyNoInteractions(authenticator);
    }

    @Test
    void aContextPathIsStrippedBeforeMatching() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("GET");
        request.setContextPath("/app");
        request.setRequestURI("/app/mcp/message");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertFalse(reached.get());
        assertEquals(401, response.getStatus());
    }

    @Test
    void aTrailingSlashStillReachesTheGate() throws Exception {
        MockHttpServletRequest request = get("/mcp/");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertFalse(reached.get(), "normalising the path must not open a bypass at /mcp/");
        assertEquals(401, response.getStatus());
    }

    @Test
    void everyMcpEndpointIsGatedAndAnAdministratorPassesOnEach() throws Exception {
        for (String path : List.of("/sse", "/mcp/message", "/mcp")) {
            MockHttpServletRequest anonymous = get(path);
            MockHttpServletResponse refusal = new MockHttpServletResponse();
            AtomicBoolean anonymousReached = new AtomicBoolean();
            gate(true).doFilter(anonymous, refusal, (req, res) -> anonymousReached.set(true));
            assertFalse(anonymousReached.get(), "must be gated: " + path);
            assertEquals(401, refusal.getStatus(), "must be gated: " + path);

            MockHttpServletRequest administrator = get(path);
            administrator.addHeader(HEADER, "Bearer admin-token");
            when(authenticator.authenticate(administrator))
                    .thenReturn(new AuthenticatedSubject("1", null));
            aSuperAdministrator(1L);
            MockHttpServletResponse pass = new MockHttpServletResponse();
            AtomicBoolean administratorReached = new AtomicBoolean();
            gate(true).doFilter(administrator, pass, (req, res) -> administratorReached.set(true));
            assertTrue(administratorReached.get(), "an administrator passes: " + path);
        }
    }

    @Test
    void eachMalformedBodyIsRefusedBeforeTheTransport() throws Exception {
        authenticated();
        for (String malformed : List.of(
                "",                                      // empty
                "not json",                              // not JSON at all
                "[]",                                    // JSON, but not an object
                "{\"jsonrpc\":\"2.0\",\"id\":1}",        // no method
                "{\"jsonrpc\":\"2.0\",\"method\":\"\"}", // blank method
                "{\"jsonrpc\":\"2.0\",\"method\":7}")) { // method is not a string
            MockHttpServletRequest request = post("/mcp/message", malformed);
            request.addHeader(HEADER, "Bearer admin-token");
            MockHttpServletResponse response = new MockHttpServletResponse();
            AtomicBoolean reached = new AtomicBoolean();

            gate(true).doFilter(request, response, (req, res) -> reached.set(true));

            assertFalse(reached.get(), "a malformed body must not reach the transport: " + malformed);
            assertEquals(400, response.getStatus(), "a malformed body is a real 4xx: " + malformed);
            assertEquals(400, codeOf(response), "and the host's envelope carries it: " + malformed);
        }
    }

    @Test
    void aBodyThatIsNotJsonIsRefused() throws Exception {
        authenticated();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/mcp");
        request.setContentType("text/plain");
        request.setContent("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}".getBytes(UTF_8));
        request.addHeader(HEADER, "Bearer admin-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertFalse(reached.get(), "the MCP transport speaks JSON; another content type is refused here");
        assertEquals(400, response.getStatus());
    }

    @Test
    void anAuthenticatedWellFormedRequestPassesAndTheBodySurvives() throws Exception {
        authenticated();
        String body = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}";
        MockHttpServletRequest request = post("/mcp", body);
        request.addHeader(HEADER, "Bearer admin-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();
        AtomicReference<byte[]> replayed = new AtomicReference<>();

        gate(true).doFilter(request, response, (req, res) -> {
            reached.set(true);
            replayed.set(ServletUtils.getBodyBytes((HttpServletRequest) req));
            ((MockHttpServletResponse) res).setStatus(200);
        });

        assertTrue(reached.get(), "an authenticated, well-formed request is let through");
        assertEquals(200, response.getStatus());
        assertNotNull(replayed.get(), "the transport can still read the body");
        assertEquals(body, new String(replayed.get(), UTF_8), "and it is the same bytes this gate read");
    }

    /**
     * Route B: the tool callbacks are assembled once, so the caller is published per request and read
     * by the callback while it runs. If the holder were not set, every published tool would act as
     * nobody; if it were not cleared, the next request on the same thread would inherit this caller.
     *
     * 路线 B：工具回调只装配一次，故调用方按请求发布、由回调在运行时读取。若不设置 holder，每个发布工具都
     * 以「无人」身份行动；若不清除，同一线程上的下一次请求会继承上一个调用方。
     */
    @Test
    void theAuthenticatedSubjectIsPublishedForTheDurationOfTheRequestOnly() throws Exception {
        authenticated();
        MockHttpServletRequest request = post("/mcp", "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\"}");
        request.addHeader(HEADER, "Bearer admin-token");
        AtomicReference<String> seen = new AtomicReference<>();

        gate(true).doFilter(request, new MockHttpServletResponse(),
                (req, res) -> seen.set(YudaoMcpCaller.current()));

        assertEquals("1", seen.get(), "the tool callback sees the caller the gate authenticated");
        assertNull(YudaoMcpCaller.current(), "the holder is cleared when the request ends");
    }

    @Test
    void aRefusedRequestPublishesNoCaller() throws Exception {
        when(authenticator.authenticate(any()))
                .thenReturn(new AuthenticatedSubject("9003", null));
        MockHttpServletRequest request = post("/mcp", "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}");
        request.addHeader(HEADER, "Bearer alex-token");

        gate(true).doFilter(request, new MockHttpServletResponse(), (req, res) -> { });

        assertNull(YudaoMcpCaller.current(), "a refused caller never becomes the acting subject");
    }

    @Test
    void anAuthenticatedStreamNeedsNoBody() throws Exception {        authenticated();
        MockHttpServletRequest request = get("/sse");
        request.addHeader("Accept", "text/event-stream");
        request.addHeader(HEADER, "Bearer admin-token");
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, new MockHttpServletResponse(), (req, res) -> reached.set(true));

        assertTrue(reached.get(), "a stream carries no JSON-RPC body to validate");
    }

    @Test
    void theMethodCeilingIsEnforced() {
        String tooLong = "a".repeat(YudaoMcpAuthGate.METHOD_MAX + 1);

        assertEquals("the JSON-RPC method exceeds the " + YudaoMcpAuthGate.METHOD_MAX + "-character limit",
                YudaoMcpAuthGate.invalidReason(
                        ("{\"jsonrpc\":\"2.0\",\"method\":\"" + tooLong + "\"}").getBytes(UTF_8)));
        assertNull(YudaoMcpAuthGate.invalidReason(
                ("{\"jsonrpc\":\"2.0\",\"method\":\"" + "a".repeat(YudaoMcpAuthGate.METHOD_MAX) + "\"}")
                        .getBytes(UTF_8)));
    }

    @Test
    void theBodyCeilingIsEnforcedBeforeParsing() {
        byte[] tooLarge = new byte[YudaoMcpAuthGate.BODY_MAX + 1];

        assertEquals("the JSON-RPC request body exceeds the " + YudaoMcpAuthGate.BODY_MAX + "-byte limit",
                YudaoMcpAuthGate.invalidReason(tooLarge));
    }

    @Test
    void anOverLargeDeclaredBodyIsRefusedWithoutReadingIt() throws Exception {
        authenticated();
        int declared = YudaoMcpAuthGate.BODY_MAX + 1;
        MockHttpServletRequest request = new MockHttpServletRequest() {
            @Override
            public int getContentLength() {
                return declared;
            }

            @Override
            public long getContentLengthLong() {
                return declared;
            }

            @Override
            public ServletInputStream getInputStream() {
                throw new AssertionError("the body must not be buffered before the size check");
            }
        };
        request.setMethod("POST");
        request.setRequestURI("/mcp");
        request.setContentType("application/json");
        request.addHeader(HEADER, "Bearer admin-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertFalse(reached.get(), "an over-large body is refused before the transport");
        assertEquals(400, response.getStatus());
        assertEquals(400, codeOf(response));
    }

    @Test
    void aChunkedBodyOverTheCeilingStopsOneBytePastTheLimit() throws Exception {
        authenticated();
        int available = YudaoMcpAuthGate.BODY_MAX + 64;
        AtomicInteger served = new AtomicInteger();
        MockHttpServletRequest request = chunkedPost("/mcp", new CountingServletInputStream(available, served));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertFalse(reached.get(), "a chunked over-large body is refused");
        assertEquals(400, response.getStatus());
        assertEquals(YudaoMcpAuthGate.BODY_MAX + 1, served.get(),
                "the gate must read at most one byte past the ceiling, not buffer the whole stream");
    }

    @Test
    void aChunkedBodyWithinTheCeilingReachesTheTransportWithItsBytes() throws Exception {
        authenticated();
        String body = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}";
        MockHttpServletRequest request = chunkedPost("/mcp", streamOver(body.getBytes(UTF_8)));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();
        AtomicReference<byte[]> replayed = new AtomicReference<>();

        gate(true).doFilter(request, response, (req, res) -> {
            reached.set(true);
            replayed.set(ServletUtils.getBodyBytes((HttpServletRequest) req));
        });

        assertTrue(reached.get(), "a chunked body under the ceiling is let through");
        assertEquals(body, new String(replayed.get(), UTF_8),
                "and the transport reads the same bytes the gate judged");
    }

    @Test
    void aJsonRpcResponseWithoutAMethodIsAccepted() {
        assertNull(YudaoMcpAuthGate.invalidReason((
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{\"tools\":[]}}").getBytes(UTF_8)));
        assertNull(YudaoMcpAuthGate.invalidReason((
                "{\"jsonrpc\":\"2.0\",\"id\":\"req-1\",\"error\":{\"code\":-32601,\"message\":\"no such method\"}}")
                .getBytes(UTF_8)));
    }

    @Test
    void aJsonRpcResponseWithoutAMethodReachesTheTransport() throws Exception {
        authenticated();
        MockHttpServletRequest request = post("/mcp/message",
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{\"protocolVersion\":\"2024-11-05\"}}");
        request.addHeader(HEADER, "Bearer admin-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertTrue(reached.get(), "a sampling / roots / elicitation response carries no method");
        assertEquals(200, response.getStatus());
    }

    @Test
    void aMessageThatIsNeitherARequestNorAResponseIsStillRefused() {
        for (String message : List.of(
                "{\"jsonrpc\":\"2.0\",\"id\":1}",
                "{\"jsonrpc\":\"2.0\",\"result\":{}}",
                "{\"jsonrpc\":\"2.0\",\"error\":{\"code\":-1}}",
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{},\"error\":{}}")) {
            assertNotNull(YudaoMcpAuthGate.invalidReason(message.getBytes(UTF_8)),
                    "must stay refused: " + message);
        }
    }

    @Test
    void theBodyCeilingDoesNotApplyToStreamsOrSessionOperations() throws Exception {
        authenticated();
        MockHttpServletRequest streamPost = post("/sse", "not json at all");
        streamPost.addHeader(HEADER, "Bearer admin-token");
        AtomicBoolean streamReached = new AtomicBoolean();

        gate(true).doFilter(streamPost, new MockHttpServletResponse(), (req, res) -> streamReached.set(true));
        assertTrue(streamReached.get(), "/sse carries no JSON-RPC body to judge");

        MockHttpServletRequest sessionDelete = new MockHttpServletRequest();
        sessionDelete.setMethod("DELETE");
        sessionDelete.setRequestURI("/mcp");
        sessionDelete.addHeader(HEADER, "Bearer admin-token");
        when(authenticator.authenticate(sessionDelete)).thenReturn(new AuthenticatedSubject("1", null));
        aSuperAdministrator(1L);
        AtomicBoolean deleteReached = new AtomicBoolean();

        gate(true).doFilter(sessionDelete, new MockHttpServletResponse(), (req, res) -> deleteReached.set(true));
        assertTrue(deleteReached.get(), "closing a streamable session carries no JSON-RPC body");
    }

    @Test
    void aBodyOnAPathThatIsNotABodyEndpointIsNotParsed() throws Exception {
        authenticated();
        MockHttpServletRequest request = post("/some/other/path", "not json");
        request.addHeader(HEADER, "Bearer admin-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean reached = new AtomicBoolean();

        gate(true).doFilter(request, response, (req, res) -> reached.set(true));

        assertTrue(reached.get());
        assertEquals(200, response.getStatus());
        verify(authenticator, never()).authenticate(any());
    }

    @Test
    void anUnauthenticatedRequestNeverRunsTheChain() throws Exception {
        MockHttpServletRequest request = get("/mcp");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain exploding = (req, res) -> {
            throw new AssertionError("the chain must not run for an unauthenticated request");
        };

        gate(true).doFilter(request, response, exploding);

        assertEquals(401, response.getStatus());
    }

    /** A POST with no {@code Content-Length}: the transport has to bound the read itself. / 不带 Content-Length 的 POST：读取上界由闸自己承担。 */
    private static MockHttpServletRequest chunkedPost(String path, ServletInputStream body) {
        MockHttpServletRequest request = new MockHttpServletRequest() {
            @Override
            public int getContentLength() {
                return -1;
            }

            @Override
            public long getContentLengthLong() {
                return -1;
            }

            @Override
            public ServletInputStream getInputStream() {
                return body;
            }
        };
        request.setMethod("POST");
        request.setRequestURI(path);
        request.setContentType("application/json");
        request.addHeader(HEADER, "Bearer admin-token");
        return request;
    }

    private static ServletInputStream streamOver(byte[] bytes) {
        return new DelegatingServletInputStream(new ByteArrayInputStream(bytes));
    }

    /** Serves a fixed number of zero bytes and counts how many the caller pulled. / 提供固定数量的零字节并记录调用方拉走了多少。 */
    private static final class CountingServletInputStream extends ServletInputStream {

        private int remaining;
        private final AtomicInteger served;

        CountingServletInputStream(int total, AtomicInteger served) {
            this.remaining = total;
            this.served = served;
        }

        @Override
        public int read() {
            if (remaining <= 0) {
                return -1;
            }
            remaining--;
            served.incrementAndGet();
            return 0;
        }

        @Override
        public int read(byte[] target, int offset, int length) {
            if (remaining <= 0) {
                return -1;
            }
            int count = Math.min(length, remaining);
            Arrays.fill(target, offset, offset + count, (byte) 0);
            remaining -= count;
            served.addAndGet(count);
            return count;
        }

        @Override
        public int available() {
            return remaining;
        }

        @Override
        public boolean isFinished() {
            return remaining == 0;
        }

        @Override
        public boolean isReady() {
            return true;
        }

        @Override
        public void setReadListener(ReadListener listener) {
        }
    }
}
