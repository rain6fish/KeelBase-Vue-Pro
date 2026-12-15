// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.protocol.ConfirmationLifecycle;
import cn.com.keelbase.runtime.governance.ConfirmationMode;
import cn.com.keelbase.runtime.governance.ConfirmationRequest;
import cn.com.keelbase.runtime.governance.ConfirmationStore;
import cn.com.keelbase.runtime.identity.CurrentPrincipal;
import cn.com.keelbase.runtime.identity.Principal;
import cn.com.keelbase.runtime.tool.ToolRegistry;
import cn.iocoder.yudao.framework.common.util.servlet.ServletUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Refuses an approval whose tool this process no longer holds, before the engine claims the row.
 *
 * <p><b>The failure this closes.</b> External tools are registered for the process lifetime. A token
 * issued before a restart names a tool the fresh registry does not hold until some session reassembles
 * it. The engine re-resolves by name at approval, so it answers 404 rather than 500 — but it claims the
 * row first, moving it out of {@code pending}, and the row is then no longer decidable. This guard runs
 * before the runtime's controller, answers 409 with a sentence, and leaves the row pending, so the same
 * token can be approved once the tool is assembled again.
 *
 * <p><b>What it does not do.</b> A decline is never refused — withdrawing a request needs no executor.
 * An unknown token is left to the runtime, which owns "not found". The caller is only pre-empted when
 * the row is one it may decide, so this guard cannot turn another operator's 403 into a 409.
 *
 * <p>关掉一种失败：批准一个本进程已不再持有的工具，而引擎先把确认行移出 `pending`、再按名字取工具。
 *
 * <p>**它关掉的失败。** 外部工具只在进程生命周期内注册。重启前签发的 token 指向一个名字，而新的注册表要等
 * 某次会话重新装配才会有它。引擎在批准时按名字重取工具，故答 404 而不是 500 —— 但它**先**认领了确认行，
 * 把行移出了 `pending`，于是那一行不再可裁决。本守卫跑在运行时控制器**之前**，答 409 加一句话，并让行留在
 * `pending`：同一个 token 在工具重新装配之后仍可批准。
 *
 * <p>**它不做的事。** 拒绝从不会被挡下 —— 撤回请求不需要执行器。未知 token 留给运行时，那是它自己的
 * 「找不到」。只有当这一行**确实是调用方可以裁决**的，才提前作答，故本守卫不会把别人的 403 变成 409。
 */
@Component
public class YudaoConfirmationToolPresenceGuard implements HandlerInterceptor {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final ConfirmationStore confirmations;
    private final ToolRegistry tools;
    private final CurrentPrincipal principals;

    public YudaoConfirmationToolPresenceGuard(ConfirmationStore confirmations, ToolRegistry tools,
                                              CurrentPrincipal principals) {
        this.confirmations = confirmations;
        this.tools = tools;
        this.principals = principals;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String token = tokenOf(path(request));
        if (token == null) {
            return true;
        }
        ConfirmationRequest row = confirmations.find(token);
        if (row == null || tools.contains(row.getToolName())) {
            return true;
        }
        if (!decidesToApprove(request) || !mayDecide(row)) {
            return true;
        }
        throw new ResponseStatusException(HttpStatus.CONFLICT,
                "the tool this confirmation names (`" + row.getToolName() + "`) is not registered in this "
                        + "process; the write cannot run, and the row stays pending until it is assembled again");
    }

    /**
     * The path under the context path — the runtime's routes are mounted at the root here, but a host
     * that sets a context path should still match.
     *
     * 上下文路径之下的路径 —— 运行时的路由在本宿主挂在根上，但设了上下文路径的宿主仍应匹配。
     */
    private static String path(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String context = request.getContextPath();
        return context != null && !context.isEmpty() && uri.startsWith(context)
                ? uri.substring(context.length())
                : uri;
    }

    /**
     * The token segment of the three decision routes: {@code /ai/confirmations/{token}},
     * {@code /ai/confirmations/{token}/approve-by} and {@code /ai/my/confirmations/{token}/decide}.
     * Anything else (the queue, a retry) is left to the runtime.
     *
     * 三条裁决路由里的 token 段。其余（队列、重试）留给运行时。
     */
    private static String tokenOf(String path) {
        String prefix;
        if (path.startsWith("/ai/my/confirmations/")) {
            prefix = "/ai/my/confirmations/";
        } else if (path.startsWith("/ai/confirmations/")) {
            prefix = "/ai/confirmations/";
        } else {
            return null;
        }
        String rest = path.substring(prefix.length());
        int slash = rest.indexOf('/');
        String token = slash < 0 ? rest : rest.substring(0, slash);
        return token.isEmpty() ? null : token;
    }

    /**
     * Whether this request would approve. The body is readable here because the host caches {@code /ai}
     * JSON bodies upstream of the interceptors; an unreadable or non-approve body is left to the runtime,
     * which is the one that answers a malformed decision.
     *
     * 这次请求是不是要批准。这里的请求体可读，是因为宿主在拦截器之前缓存了 {@code /ai} 的 JSON 请求体；
     * 读不出来或不是批准时一律留给运行时，格式错误由它作答。
     */
    private static boolean decidesToApprove(HttpServletRequest request) {
        if (!ServletUtils.isJsonRequest(request)) {
            return false;
        }
        try {
            JsonNode body = JSON.readTree(request.getReader());
            JsonNode decision = body == null ? null : body.get("decision");
            if (decision == null || !decision.isTextual()) {
                return false;
            }
            return ConfirmationLifecycle.APPROVE.equals(
                    ConfirmationLifecycle.normalizeDecision(decision.asText()));
        } catch (IOException | IllegalArgumentException unreadable) {
            return false;
        }
    }

    /**
     * Whether the caller is the one the runtime would let decide this row — the operator for an
     * immediate confirmation, a manager for an approval one. A caller that fails this is left to the
     * runtime's own refusal rather than shown a 409.
     *
     * 调用方是不是运行时允许裁决这一行的人——即时确认是操作者本人，审批确认是管理员。不满足者留给运行时
     * 自己的拒绝，而不是看到 409。
     */
    private boolean mayDecide(ConfirmationRequest row) {
        Principal principal = principals.current();
        return ConfirmationMode.APPROVAL.equals(row.getMode())
                ? principal.isManager()
                : principal.userId().equals(row.getOperatorId());
    }
}
