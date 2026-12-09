// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.runtime.identity.AuthenticatedSubject;
import cn.com.keelbase.runtime.security.CallerAuthenticator;
import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.common.util.servlet.ServletUtils;
import cn.iocoder.yudao.framework.web.core.filter.CacheRequestBodyWrapper;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

/**
 * <p>Refuses an unauthenticated caller at the host's MCP endpoints before the MCP handler runs, and
 * refuses a JSON-RPC body that no MCP transport should accept.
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
 * <p>On the body-carrying endpoints ({@code sse-message-endpoint}, the streamable endpoint) a POST must
 * carry an {@code application/json} body that is a JSON object with a non-empty string {@code method}
 * of at most {@link #METHOD_MAX} characters, and no more than {@link #BODY_MAX} bytes. A violation is
 * a real 400 before any business logic runs, and a valid request is wrapped with the upstream body
 * cache so the transport still reads the same bytes this gate read.
 *
 * <p>Both refusals use the host's {@link CommonResult} envelope, so a client sees the same shape here
 * as at every other host endpoint.
 *
 * <p>The gate is inert when the MCP server is off. The default-off state therefore answers exactly as
 * it did before this class existed.
 *
 * 在 MCP 处理器运行之前，把未认证的调用方挡在宿主的 MCP 端点之外，并把 MCP 传输层不该接受的 JSON-RPC
 * 正文也挡掉。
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
 * <p>在带正文的端点（{@code sse-message-endpoint} 与流式端点）上，POST 必须携带 {@code application/json}
 * 正文：正文为 JSON 对象、{@code method} 为非空字符串且不超过 {@link #METHOD_MAX} 个字符、正文不超过
 * {@link #BODY_MAX} 字节。违规者在任何业务逻辑之前得到真 400；合法请求经上游的正文缓存包装，传输层读到的
 * 仍是本闸读过的同一份字节。
 *
 * <p>两种拒绝都用宿主的 {@link CommonResult} 信封，客户端在这里看到的形状与宿主其它端点一致。
 *
 * <p>MCP 服务端关闭时本闸不动作，默认关的现状与本类出现之前完全一致。
 */
public class YudaoMcpAuthGate implements Filter {

    /** A bearer token longer than this is refused without touching the token store. / 超过此长度的 bearer 令牌不再查令牌库，直接拒。 */
    static final int MAX_TOKEN_LENGTH = 2048;

    /**
     * The JSON-RPC {@code method} ceiling. Real MCP methods are short ({@code initialize},
     * {@code tools/list}, {@code tools/call}); the bound is here so a request cannot hand the
     * transport an unbounded string. / 真实 MCP 方法名都很短，上限在此，免得把无界字符串交给传输层。
     */
    static final int METHOD_MAX = 128;

    /** The body ceiling: 1 MiB. Above it the answer is a 400 before the body is parsed. / 正文字节上限：1 MiB，超过即在解析之前答 400。 */
    static final int BODY_MAX = 1024 * 1024;

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String CHALLENGE =
            "Bearer realm=\"keelbase-mcp\", error=\"invalid_token\"";

    private final boolean enabled;
    private final String tokenHeader;
    private final Set<String> mcpPaths;
    private final Set<String> bodyPaths;
    private final CallerAuthenticator callerAuthenticator;

    public YudaoMcpAuthGate(boolean enabled, String tokenHeader, Set<String> mcpPaths,
                            Set<String> bodyPaths, CallerAuthenticator callerAuthenticator) {
        this.enabled = enabled;
        this.tokenHeader = tokenHeader;
        this.mcpPaths = Set.copyOf(mcpPaths);
        this.bodyPaths = Set.copyOf(bodyPaths);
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
            if (caller == null || caller.subject() == null || caller.subject().isBlank()) {
                refusal = "the bearer token does not name an administrator";
            }
        }
        if (refusal != null) {
            httpResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            httpResponse.setHeader("WWW-Authenticate", CHALLENGE);
            ServletUtils.writeJSON(httpResponse,
                    CommonResult.error(GlobalErrorCodeConstants.UNAUTHORIZED.getCode(), refusal));
            return;
        }
        // Only a POST to a body-carrying endpoint has a JSON-RPC request body to judge; the SSE stream
        // (GET) and the streamable protocol's session operations (GET / DELETE) carry none.
        // 只有带正文端点上的 POST 才有 JSON-RPC 请求体要判；SSE 流（GET）与流式协议的会话操作（GET / DELETE）
        // 都不带正文。
        if (!bodyPaths.contains(pathOf(httpRequest))
                || !"POST".equalsIgnoreCase(httpRequest.getMethod())) {
            chain.doFilter(request, response);
            return;
        }
        if (!ServletUtils.isJsonRequest(httpRequest)) {
            httpResponse.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            ServletUtils.writeJSON(httpResponse, CommonResult.error(
                    GlobalErrorCodeConstants.BAD_REQUEST.getCode(),
                    "the MCP JSON-RPC request must use application/json"));
            return;
        }
        CacheRequestBodyWrapper cached = new CacheRequestBodyWrapper(httpRequest);
        String invalid = invalidReason(ServletUtils.getBodyBytes(cached));
        if (invalid != null) {
            httpResponse.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            ServletUtils.writeJSON(httpResponse,
                    CommonResult.error(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), invalid));
            return;
        }
        chain.doFilter(cached, response);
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
     * Why this request's body is not a usable JSON-RPC message, or {@code null} when it is.
     *
     * <p>The order is deliberate: size before parse, so an oversized body is refused without being
     * decoded; then the shape; then the one field every client-to-server MCP message must carry.
     *
     * 这次请求的正文为什么不是可用的 JSON-RPC 消息；可用时返回 {@code null}。
     *
     * <p>顺序是刻意的：先看大小再解析，超限的正文不必解码；再看形状；最后看每条客户端→服务端 MCP 消息都必须
     * 带的那个字段。
     */
    static String invalidReason(byte[] body) {
        if (body == null || body.length == 0) {
            return "the JSON-RPC request body is empty";
        }
        if (body.length > BODY_MAX) {
            return "the JSON-RPC request body exceeds the " + BODY_MAX + "-byte limit";
        }
        JsonNode node;
        try {
            node = JsonUtils.getObjectMapper().readTree(body);
        } catch (JacksonException notJson) {
            // Rejected as a client mistake, not logged as a server error: a malformed body is exactly
            // what this check exists for.
            // 按客户端错误处理、不记成服务端错误：本检查存在的理由正是这种畸形正文。
            return "the JSON-RPC request body is not valid JSON";
        }
        if (node == null || !node.isObject()) {
            return "the JSON-RPC request body must be a JSON object";
        }
        JsonNode method = node.get("method");
        if (method == null || !method.isString() || method.asString().isBlank()) {
            return "the JSON-RPC method must be a non-empty string";
        }
        if (method.asString().length() > METHOD_MAX) {
            return "the JSON-RPC method exceeds the " + METHOD_MAX + "-character limit";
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

    /**
     * The request path without its context path and without a trailing slash, so the configured
     * endpoint and the concrete request agree. / 去掉上下文路径与尾部斜杠的请求路径，好让配置的端点与具体
     * 请求对得上。
     */
    private static String pathOf(HttpServletRequest request) {
        String path = request.getRequestURI();
        String context = request.getContextPath();
        if (context != null && !context.isEmpty() && path.startsWith(context)) {
            path = path.substring(context.length());
        }
        return path.length() > 1 && path.endsWith("/")
                ? path.substring(0, path.length() - 1)
                : path;
    }
}
