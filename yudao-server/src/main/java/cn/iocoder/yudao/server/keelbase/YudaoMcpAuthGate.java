// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.runtime.identity.AuthenticatedSubject;
import cn.com.keelbase.runtime.security.CallerAuthenticator;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;

/**
 * <p>Refuses an unauthenticated caller at the host's MCP endpoints before the MCP handler runs.
 *
 * <p>The MCP server auto-configuration mounts {@code /sse}, {@code /mcp/message} and {@code /mcp} as
 * soon as {@code spring.ai.mcp.server.enabled} is true, and the AI module's security configuration
 * permits those paths without asking who is calling. When the server is on, the tool callbacks the
 * host publishes (today the eight {@code ps_*} tools of {@code PersonService}) are therefore reachable
 * by anybody who can open a socket. This gate is the wall the host builds in front of that surface:
 * it demands a console administrator's bearer token, answers a real HTTP 401 itself when the token is
 * missing, malformed, or unknown, and lets the request reach the MCP handler only after
 * {@link CallerAuthenticator} has established an administrator subject.
 *
 * <p>It refuses a token that arrives only as the {@code token} query parameter. Yudao's shared token
 * helper accepts that parameter for WebSocket callers, but a URL-borne MCP token would be written to
 * access logs and proxies; the gate requires the {@code Authorization} header and does not fall back.
 *
 * <p>The gate is inert when the MCP server is off. The default-off state therefore answers exactly as
 * it did before this class existed.
 *
 * 在 MCP 处理器运行之前，把未认证的调用方挡在宿主的 MCP 端点之外。
 *
 * <p>只要 {@code spring.ai.mcp.server.enabled} 为真，MCP 服务端自动配置就会挂上 {@code /sse}、
 * {@code /mcp/message} 与 {@code /mcp}，而 AI 模块的安全配置对这些路径一律放行、不问调用方是谁。于是服务端
 * 打开时，宿主发布的工具回调（今天就是 {@code PersonService} 那八个 {@code ps_*} 工具）对任何能建连的人
 * 都可达。本闸就是宿主砌在那张面前面的墙：它要求控制台管理员的 bearer 令牌，令牌缺失、形状不对或查不到时
 * **由它自己**答真 HTTP 401，只有 {@link CallerAuthenticator} 认出管理员主体之后，请求才到达 MCP 处理器。
 *
 * <p>只以 {@code token} 查询参数送达的令牌一律拒收。芋道共用的取令牌工具为 WebSocket 调用方保留了该参数，
 * 但 URL 上的 MCP 令牌会落进访问日志与代理；本闸只认 {@code Authorization} 头，不做回退。
 *
 * <p>MCP 服务端关闭时本闸不动作，默认关的现状与本类出现之前完全一致。
 */
public class YudaoMcpAuthGate implements Filter {

    /** A bearer token longer than this is refused without touching the token store. / 超过此长度的 bearer 令牌不再查令牌库，直接拒。 */
    static final int MAX_TOKEN_LENGTH = 2048;

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String CHALLENGE =
            "Bearer realm=\"keelbase-mcp\", error=\"invalid_token\"";

    private final boolean enabled;
    private final String tokenHeader;
    private final Set<String> mcpPaths;
    private final CallerAuthenticator callerAuthenticator;

    public YudaoMcpAuthGate(boolean enabled, String tokenHeader, Set<String> mcpPaths,
                            CallerAuthenticator callerAuthenticator) {
        this.enabled = enabled;
        this.tokenHeader = tokenHeader;
        this.mcpPaths = Set.copyOf(mcpPaths);
        this.callerAuthenticator = callerAuthenticator;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!enabled
                || !(request instanceof HttpServletRequest httpRequest)
                || !(response instanceof HttpServletResponse httpResponse)
                || !mcpPaths.contains(pathOf(httpRequest))
                || isCorsPreflight(httpRequest)) {
            chain.doFilter(request, response);
            return;
        }
        String refusal = refusalFor(httpRequest);
        if (refusal == null) {
            AuthenticatedSubject caller = callerAuthenticator.authenticate(httpRequest);
            if (caller == null || caller.subject() == null) {
                refusal = "the bearer token does not name an administrator";
            }
        }
        if (refusal != null) {
            refuse(httpResponse, refusal);
            return;
        }
        chain.doFilter(request, response);
    }

    /**
     * Shape checks run before the token store is asked, so an empty, malformed or oversized header
     * never becomes a lookup. / 形状校验先于令牌库，空头、畸形头与超长头都不会变成一次查库。
     */
    private String refusalFor(HttpServletRequest request) {
        String header = request.getHeader(tokenHeader);
        if (header == null || header.isBlank()) {
            return "missing the Authorization bearer token";
        }
        String trimmed = header.trim();
        if (!trimmed.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            return "the Authorization header must use the Bearer scheme";
        }
        String token = trimmed.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            return "the bearer token is empty";
        }
        if (token.length() > MAX_TOKEN_LENGTH) {
            return "the bearer token is too long";
        }
        for (int i = 0; i < token.length(); i++) {
            char c = token.charAt(i);
            if (c <= 0x20 || c >= 0x7f) {
                return "the bearer token contains whitespace or a non-ASCII character";
            }
        }
        return null;
    }

    /**
     * A browser preflight carries no credentials by design; refusing it here would break a
     * browser-based MCP client before its real request. The actual call still needs the header.
     * / 浏览器预检本来就不带凭据；在这里拒它会先一步打断浏览器类 MCP 客户端。真正的那次调用仍要头。
     */
    private static boolean isCorsPreflight(HttpServletRequest request) {
        return "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    private static void refuse(HttpServletResponse response, String reason) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setHeader("WWW-Authenticate", CHALLENGE);
        response.setContentType("application/json;charset=UTF-8");
        // The fixed shape is JSON-RPC-adjacent on purpose: an MCP client reads a status code first,
        // and a body it cannot parse must not look like a tool result.
        // 固定形状刻意贴近 JSON-RPC：MCP 客户端先读状态码，解析不了的正文也不会被当成工具结果。
        var writer = response.getWriter();
        writer.write("{\"code\":401,\"message\":\"unauthorized: " + reason + "\"}");
        writer.flush();
    }

    private static String pathOf(HttpServletRequest request) {
        String path = request.getRequestURI();
        String context = request.getContextPath();
        return context != null && !context.isEmpty() && path.startsWith(context)
                ? path.substring(context.length())
                : path;
    }
}
