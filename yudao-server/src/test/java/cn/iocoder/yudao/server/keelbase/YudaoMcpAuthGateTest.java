// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cn.com.keelbase.runtime.identity.AuthenticatedSubject;
import cn.com.keelbase.runtime.security.CallerAuthenticator;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * <p>The negative case is the point: a request that proves nothing stops at the gate, never reaches the
 * MCP handler, and hears a real HTTP 401. The boundary checks (scheme, emptiness, length, a
 * query-parameter token) are refused <b>before</b> the token store is asked, so a malformed header
 * cannot become a lookup. A valid administrator is the positive control that the gate is not a blanket
 * deny, and the disabled server is the control that the default-off state did not change.
 *
 * <p>反向用例才是本类的重点：证明不了任何东西的请求停在闸上、从不抵达 MCP 处理器，并收到真 HTTP 401。
 * 边界校验（协议、空值、长度、只以查询参数送来）都在**查令牌库之前**拒掉，故畸形头不会变成一次查库。
 * 有效管理员是「本闸并非一律拒绝」的正向对照，服务端关闭则是「默认关的现状没有改变」的对照。
 */
class YudaoMcpAuthGateTest {

    private static final Set<String> MCP_PATHS = Set.of("/sse", "/mcp/message", "/mcp");
    private static final String HEADER = "Authorization";

    private CallerAuthenticator authenticator;
    private HttpServletRequest request;
    private HttpServletResponse response;
    private FilterChain chain;
    private StringWriter body;

    @BeforeEach
    void setUp() throws Exception {
        authenticator = mock(CallerAuthenticator.class);
        request = mock(HttpServletRequest.class);
        response = mock(HttpServletResponse.class);
        chain = mock(FilterChain.class);
        body = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(body));
        when(request.getRequestURI()).thenReturn("/mcp");
        when(request.getContextPath()).thenReturn("");
    }

    private YudaoMcpAuthGate gate(boolean enabled) {
        return new YudaoMcpAuthGate(enabled, HEADER, MCP_PATHS, authenticator);
    }

    @Test
    void anUnmountedServerLeavesEveryRequestAlone() throws Exception {
        gate(false).doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verify(authenticator, never()).authenticate(request);
        verify(response, never()).setStatus(401);
        assertEquals("", body.toString());
    }

    @Test
    void aRequestWithoutABearerTokenGetsAReal401AndNeverReachesTheHandler() throws Exception {
        when(request.getHeader(HEADER)).thenReturn(null);

        gate(true).doFilter(request, response, chain);

        verify(response).setStatus(401);
        verify(response).setHeader(eq("WWW-Authenticate"), contains("Bearer"));
        verify(chain, never()).doFilter(request, response);
        // Shape refused before the token store: no lookup happens for a header that proves nothing.
        // 形状不合格先拒，令牌库一次都不查。
        verify(authenticator, never()).authenticate(request);
        assertTrue(body.toString().contains("\"code\":401"), body.toString());
    }

    @Test
    void aNonBearerSchemeIsRefusedWithoutAskingTheTokenStore() throws Exception {
        when(request.getHeader(HEADER)).thenReturn("Basic dXNlcjpwYXNz");

        gate(true).doFilter(request, response, chain);

        verify(response).setStatus(401);
        verify(chain, never()).doFilter(request, response);
        verify(authenticator, never()).authenticate(request);
    }

    @Test
    void anEmptyBearerTokenIsRefused() throws Exception {
        when(request.getHeader(HEADER)).thenReturn("Bearer    ");

        gate(true).doFilter(request, response, chain);

        verify(response).setStatus(401);
        verify(chain, never()).doFilter(request, response);
        verify(authenticator, never()).authenticate(request);
    }

    @Test
    void anOverlongTokenIsRefusedWithoutAskingTheTokenStore() throws Exception {
        when(request.getHeader(HEADER))
                .thenReturn("Bearer " + "a".repeat(YudaoMcpAuthGate.MAX_TOKEN_LENGTH + 1));

        gate(true).doFilter(request, response, chain);

        verify(response).setStatus(401);
        verify(chain, never()).doFilter(request, response);
        verify(authenticator, never()).authenticate(request);
    }

    @Test
    void aTokenSentOnlyAsAQueryParameterDoesNotStandInForTheHeader() throws Exception {
        when(request.getHeader(HEADER)).thenReturn(null);
        when(request.getParameter("token")).thenReturn("a-valid-looking-token");

        gate(true).doFilter(request, response, chain);

        verify(response).setStatus(401);
        verify(chain, never()).doFilter(request, response);
        verify(authenticator, never()).authenticate(request);
    }

    @Test
    void anUnknownTokenIsRefusedWithAReal401() throws Exception {
        when(request.getHeader(HEADER)).thenReturn("Bearer unknown-token");
        when(authenticator.authenticate(request)).thenReturn(null);

        gate(true).doFilter(request, response, chain);

        verify(response).setStatus(401);
        verify(chain, never()).doFilter(request, response);
        assertTrue(body.toString().contains("\"code\":401"), body.toString());
    }

    @Test
    void anAdministratorIsLetThrough() throws Exception {
        when(request.getHeader(HEADER)).thenReturn("Bearer admin-token");
        when(authenticator.authenticate(request)).thenReturn(new AuthenticatedSubject("1", null));

        gate(true).doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verify(response, never()).setStatus(401);
        assertEquals("", body.toString());
    }

    @Test
    void aNonMcpPathIsNotTouchedEvenWhenTheGateIsOn() throws Exception {
        when(request.getRequestURI()).thenReturn("/admin-api/system/user/page");
        when(request.getHeader(HEADER)).thenReturn(null);

        gate(true).doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verify(authenticator, never()).authenticate(request);
        verify(response, never()).setStatus(401);
    }

    @Test
    void aCorsPreflightIsNotAnMcpCall() throws Exception {
        when(request.getMethod()).thenReturn("OPTIONS");
        when(request.getHeader(HEADER)).thenReturn(null);

        gate(true).doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verify(authenticator, never()).authenticate(request);
        verify(response, never()).setStatus(401);
    }

    @Test
    void aContextPathIsStrippedBeforeMatching() throws Exception {
        when(request.getContextPath()).thenReturn("/app");
        when(request.getRequestURI()).thenReturn("/app/mcp/message");
        when(request.getHeader(HEADER)).thenReturn(null);

        gate(true).doFilter(request, response, chain);

        verify(response).setStatus(401);
        verify(chain, never()).doFilter(request, response);
    }

    @Test
    void everyMcpEndpointIsGatedWhileAnAdministratorPassesOnEach() throws Exception {
        for (String path : MCP_PATHS) {
            HttpServletRequest each = mock(HttpServletRequest.class);
            when(each.getRequestURI()).thenReturn(path);
            when(each.getContextPath()).thenReturn("");
            when(each.getHeader(HEADER)).thenReturn("Bearer admin-token");
            when(authenticator.authenticate(each)).thenReturn(new AuthenticatedSubject("1", null));

            FilterChain eachChain = mock(FilterChain.class);
            gate(true).doFilter(each, response, eachChain);

            verify(eachChain).doFilter(each, response);
        }
    }
}
