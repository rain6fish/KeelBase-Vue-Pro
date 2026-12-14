// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.runtime.identity.AuthenticatedSubject;
import cn.com.keelbase.runtime.security.CallerAuthenticator;
import cn.iocoder.yudao.framework.common.biz.system.permission.PermissionCommonApi;
import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.common.util.servlet.ServletUtils;
import cn.iocoder.yudao.framework.tenant.core.util.TenantUtils;
import cn.iocoder.yudao.framework.web.core.filter.CacheRequestBodyWrapper;
import cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils;
import cn.iocoder.yudao.module.system.enums.permission.RoleCodeEnum;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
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
 * <p><b>The token namespace is not enough.</b> The console signs member-shaped users and administrators
 * into the same token namespace, so any console login would otherwise reach the tool face. After the
 * caller is established, the gate asks the host's own permission table whether that user holds
 * {@link RoleCodeEnum#SUPER_ADMIN} — the same question, and the same source, the host asks wherever it
 * needs "is this a super administrator" — and refuses a console user without it. A role read that fails
 * answers "no": a check that could not be completed is not evidence of a grant.
 *
 * <p>On the body-carrying endpoints ({@code sse-message-endpoint}, the streamable endpoint) a POST must
 * carry an {@code application/json} JSON object of no more than {@link #BODY_MAX} bytes whose shape is
 * either a request or notification (a non-empty string {@code method} of at most {@link #METHOD_MAX}
 * characters) or a response to a server-initiated request (an {@code id} and exactly one of
 * {@code result} or {@code error}). The size is refused from the declared {@code Content-Length} before
 * the body is read, and a chunked body is read with that same ceiling, so an oversized body is never
 * buffered whole. A violation is a real 400 before any business logic runs, and a valid request is
 * wrapped so the transport still reads the same bytes this gate read.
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
 * <p><b>只看令牌命名空间不够。</b>控制台把普通用户与管理员签进同一个命名空间，于是任何一次控制台登录都会抵达
 * 工具面。认出调用方之后，本闸再向宿主自己的权限表问一次该用户是否持 {@link RoleCodeEnum#SUPER_ADMIN}——这与
 * 宿主在别处判「是不是超管」是**同一问、同一来源**——没有就拒。角色读取出错一律答「否」：**没查完的检查不是
 * 授权成立的证据。**
 *
 * <p>在带正文的端点（{@code sse-message-endpoint} 与流式端点）上，POST 必须携带不超过 {@link #BODY_MAX}
 * 字节的 {@code application/json} JSON 对象：其形状要么是请求或通知（{@code method} 为非空字符串且不超过
 * {@link #METHOD_MAX} 个字符），要么是对服务端发起请求的响应（有 {@code id}、恰有 {@code result} 或
 * {@code error} 之一）。大小先按声明的 {@code Content-Length} 判、此时正文一个字节都还没读；块传输则按同一
 * 上界有界读取，故超大正文不会被整体缓冲。违规者在任何业务逻辑之前得到真 400；合法请求经包装后，传输层读到
 * 的仍是本闸读过的同一份字节。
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

    /** The body ceiling: 1 MiB. Above it the answer is a 400 before the body is buffered. / 正文字节上限：1 MiB，超过即在缓冲之前答 400。 */
    static final int BODY_MAX = 1024 * 1024;

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String CHALLENGE =
            "Bearer realm=\"keelbase-mcp\", error=\"invalid_token\"";

    private final boolean enabled;
    private final String tokenHeader;
    private final Set<String> mcpPaths;
    private final Set<String> bodyPaths;
    private final CallerAuthenticator callerAuthenticator;
    private final PermissionCommonApi permissions;

    public YudaoMcpAuthGate(boolean enabled, String tokenHeader, Set<String> mcpPaths,
                            Set<String> bodyPaths, CallerAuthenticator callerAuthenticator,
                            PermissionCommonApi permissions) {
        this.enabled = enabled;
        this.tokenHeader = tokenHeader;
        this.mcpPaths = Set.copyOf(mcpPaths);
        this.bodyPaths = Set.copyOf(bodyPaths);
        this.callerAuthenticator = callerAuthenticator;
        this.permissions = permissions;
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
        AuthenticatedSubject caller = null;
        if (refusal == null) {
            caller = callerAuthenticator.authenticate(httpRequest);
            if (caller == null || caller.subject() == null || caller.subject().isBlank()) {
                refusal = "the bearer token does not name an administrator";
            } else if (!isSuperAdministrator(caller.subject(), httpRequest)) {
                // A console user who is not a super administrator is an authenticated caller, but this
                // surface is an administrator surface; say which check failed.
                // 通过认证但不是超管的控制台用户仍然是已认证调用方，但这是管理员面；点名是哪一条没过。
                refusal = "the bearer token does not name a super administrator";
            }
        }
        if (refusal != null) {
            httpResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            httpResponse.setHeader("WWW-Authenticate", CHALLENGE);
            ServletUtils.writeJSON(httpResponse,
                    CommonResult.error(GlobalErrorCodeConstants.UNAUTHORIZED.getCode(), refusal));
            return;
        }
        // Publish the authenticated subject for this request only. The tool callbacks the MCP server
        // runs are assembled once, so a callback cannot capture its caller the way the chat path does;
        // it reads this holder while the request is being served. Cleared in `finally`, so a pooled
        // thread never carries one caller's identity into the next request.
        // 只在本次请求期间发布已认证主体。MCP 服务端执行的回调只装配一次，故回调无法像聊天路径那样捕获调用方；
        // 它在请求服务期间读这个 holder。`finally` 清除，池化线程不会把上一个调用方的身份带进下一次请求。
        YudaoMcpCaller.set(caller.subject());
        try {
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
                refuseBadRequest(httpResponse, "the MCP JSON-RPC request must use application/json");
                return;
            }
            // Refuse on the declared length before a single byte is read, and bound the read when the
            // length is unknown (chunked), so an oversized body is never buffered whole.
            // 先按声明的长度拒绝、一个字节都不读；长度未知（块传输）时给读取加上界，超大正文因此不会被整体缓冲。
            long declaredLength = httpRequest.getContentLengthLong();
            if (declaredLength > BODY_MAX) {
                refuseBadRequest(httpResponse, bodyTooLargeReason());
                return;
            }
            HttpServletRequest judged;
            byte[] body;
            if (declaredLength >= 0) {
                CacheRequestBodyWrapper cached = new CacheRequestBodyWrapper(httpRequest);
                judged = cached;
                body = ServletUtils.getBodyBytes(cached);
            } else {
                body = readBoundedBody(httpRequest);
                if (body == null) {
                    refuseBadRequest(httpResponse, bodyTooLargeReason());
                    return;
                }
                judged = new InMemoryBodyRequest(httpRequest, body);
            }
            String invalid = invalidReason(body);
            if (invalid != null) {
                refuseBadRequest(httpResponse, invalid);
                return;
            }
            chain.doFilter(judged, response);
        } finally {
            YudaoMcpCaller.clear();
        }
    }

    private static String bodyTooLargeReason() {
        return "the JSON-RPC request body exceeds the " + BODY_MAX + "-byte limit";
    }

    private static void refuseBadRequest(HttpServletResponse response, String reason) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        ServletUtils.writeJSON(response, CommonResult.error(
                GlobalErrorCodeConstants.BAD_REQUEST.getCode(), reason));
    }

    /**
     * Reads at most {@link #BODY_MAX} + 1 bytes, or returns {@code null} the moment the stream offers
     * one byte past the ceiling. / 最多读 {@link #BODY_MAX} + 1 个字节；一旦流多给一个字节就返回
     * {@code null}。
     */
    private static byte[] readBoundedBody(HttpServletRequest request) throws IOException {
        ServletInputStream input = request.getInputStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int total = 0;
        while (total <= BODY_MAX) {
            int read = input.read(buffer, 0, Math.min(buffer.length, BODY_MAX + 1 - total));
            if (read == -1) {
                break;
            }
            out.write(buffer, 0, read);
            total += read;
        }
        return total > BODY_MAX ? null : out.toByteArray();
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
     * Whether the authenticated subject holds the host's super-administrator role.
     *
     * <p>The question is asked of {@link PermissionCommonApi}, the source the host's own REST checks
     * use, so this gate adds no second definition of "administrator". The role read is cache-backed
     * per user and per role, so it adds one lookup, not one per role. The tenant is the one the
     * request names — the same header {@code TenantContextWebFilter} reads — falling back to
     * {@link YudaoCallerTenant} exactly as the tool path does when no tenant is present.
     *
     * <p>Any failure answers {@code false}: a role check that could not run must not become a grant.
     *
     * 该已认证主体是否持有宿主的超级管理员角色。
     *
     * <p>这一问交给 {@link PermissionCommonApi}——宿主自己的 REST 判据用的就是它——故本闸**不是**第二套
     * 「管理员」定义。角色读取按用户、按角色走缓存，故只增一次查询，不是逐角色查询。租户取请求自述的那一个
     * （与 {@code TenantContextWebFilter} 读的是同一个头），没有时按 {@link YudaoCallerTenant} 回落，与工具
     * 路径一致。
     *
     * <p>任何失败都答 {@code false}：**没跑成的角色检查不能变成一次授权。**
     */
    private boolean isSuperAdministrator(String subject, HttpServletRequest request) {
        long userId;
        try {
            userId = Long.parseLong(subject);
        } catch (NumberFormatException notAnId) {
            return false;
        }
        Long requestedTenant = WebFrameworkUtils.getTenantId(request);
        long tenantId = requestedTenant != null ? requestedTenant : YudaoCallerTenant.current();
        try {
            return Boolean.TRUE.equals(TenantUtils.execute(tenantId,
                    () -> permissions.hasAnyRoles(userId, RoleCodeEnum.SUPER_ADMIN.getCode())));
        } catch (RuntimeException cannotRead) {
            return false;
        }
    }

    /**
     * Why this request's body is not a usable JSON-RPC message, or {@code null} when it is.
     *
     * <p>A message is either a request or notification (a non-empty string {@code method}) or a
     * response to a server-initiated request (an {@code id} and exactly one of {@code result} or
     * {@code error}, and no {@code method}). Anything else is refused.
     *
     * 这次请求的正文为什么不是可用的 JSON-RPC 消息；可用时返回 {@code null}。
     *
     * <p>一条消息要么是请求或通知（{@code method} 为非空字符串），要么是对服务端发起请求的响应（有
     * {@code id}、恰有 {@code result} 或 {@code error} 之一、且没有 {@code method}）。其余一律拒收。
     */
    static String invalidReason(byte[] body) {
        if (body == null || body.length == 0) {
            return "the JSON-RPC request body is empty";
        }
        if (body.length > BODY_MAX) {
            return bodyTooLargeReason();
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
        if (method == null) {
            // MCP lets the server ask the client (sampling, roots/list, elicitation); the client's
            // answer carries no method, only its id and the result or error.
            // MCP 允许服务端向客户端发起请求（sampling、roots/list、elicitation），客户端的回应没有
            // method，只有 id 与 result 或 error。
            if (isJsonRpcResponse(node)) {
                return null;
            }
            return "the JSON-RPC message must be a request with a method or a response with an id and one of result or error";
        }
        if (!method.isString() || method.asString().isBlank()) {
            return "the JSON-RPC method must be a non-empty string";
        }
        if (method.asString().length() > METHOD_MAX) {
            return "the JSON-RPC method exceeds the " + METHOD_MAX + "-character limit";
        }
        return null;
    }

    private static boolean isJsonRpcResponse(JsonNode node) {
        boolean hasResult = node.has("result");
        boolean hasError = node.has("error");
        return node.has("id") && hasResult != hasError;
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

    /**
     * Replays a body the gate read itself, so a chunked request whose length was unknown still reaches
     * the transport with the exact bytes that were judged.
     * / 重放本闸自己读过的正文，使长度未知的块传输请求仍以被判过的那份字节抵达传输层。
     */
    private static final class InMemoryBodyRequest extends HttpServletRequestWrapper {

        private final byte[] body;

        InMemoryBodyRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }

        @Override
        public int getContentLength() {
            return body.length;
        }

        @Override
        public long getContentLengthLong() {
            return body.length;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream input = new ByteArrayInputStream(body);
            return new ServletInputStream() {

                @Override
                public int read() {
                    return input.read();
                }

                @Override
                public int read(byte[] target, int offset, int length) {
                    return input.read(target, offset, length);
                }

                @Override
                public int available() {
                    return input.available();
                }

                @Override
                public boolean isFinished() {
                    return input.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                }
            };
        }
    }
}
