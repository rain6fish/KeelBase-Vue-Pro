// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.com.keelbase.runtime.identity.AuthenticatedSubject;
import cn.iocoder.yudao.framework.common.biz.system.logger.OperateLogCommonApi;
import cn.iocoder.yudao.framework.common.biz.system.logger.dto.OperateLogCreateReqDTO;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.monitor.TracerUtils;
import cn.iocoder.yudao.framework.common.util.servlet.ServletUtils;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

import static cn.iocoder.yudao.server.enums.LogRecordConstants.*;

/**
 * <p>Records the human actions the AI runtime's controllers take, in the host's own operation log:
 * one line per chat request and one per confirmation decision, approve-by, or re-execution. The runtime
 * controllers live in {@code cn.com.keelbase.runtime.web}, so the host cannot put {@code @LogRecord} on
 * them without dragging its logging framework into the runtime; this interceptor is the host-side seam
 * instead. It only records — {@code preHandle} always answers {@code true}, and every write sits inside
 * a try/catch, so a logging failure can never fail the request.
 *
 * <p><b>Who the line belongs to is read from the verified token, never from the acting caller.</b>
 * {@code ActingCallerId} answers the <em>initiator</em> whose identity a governed write executes as,
 * and its scope has already exited by the time {@code afterCompletion} runs. Using it here would file an
 * approval under the person who was approved — the exact wrong direction. The token's subject is the
 * person who made this request, which is the person the operation log names.
 *
 * <p><b>Failure is recorded in {@code success}, {@code action} and {@code extra}.</b> A refusal or a failed
 * attempt sets {@code success=false} and says why in the action text and
 * {@code extra.httpStatus}/{@code extra.outcome}. Whether it was a refusal is read off the host's own
 * envelope ({@code extra.businessCode}), because a business failure travels as HTTP 200 with the error only
 * in the body; {@code extra.httpStatus} still records what actually went over the wire. Writers that leave
 * {@code success} null keep the column's default {@code 1}, so only these lines change meaning.
 *
 * 把 AI 运行时控制器上发生的人的动作，记进宿主自己的操作日志：一次助手对话一行，每条确认裁决、批准、
 * 再执行各一行。运行时控制器住在 {@code cn.com.keelbase.runtime.web}，宿主要给它们加 {@code @LogRecord}
 * 就得把自己的日志框架带进运行时；本拦截器是宿主侧的接缝。它只记录——{@code preHandle} 一律答 {@code true}，
 * 每次写都包在 try/catch 里，故日志写失败永远不会让请求失败。
 *
 * <p><b>这一行属于谁，读自已验证的令牌，绝不读「正在代谁执行」。</b> {@code ActingCallerId} 答的是治理写
 * **以谁的**身份执行的**发起人**，而它的作用域在 {@code afterCompletion} 跑到时早已退出。用它会把审批行记到
 * **被审批的人**头上——方向正好反了。令牌主体才是**发出这次请求的人**，也正是操作日志该记的人。
 *
 * <p><b>失败记在 {@code success}、{@code action} 与 {@code extra} 里。</b>拒绝或失败的尝试把
 * {@code success} 置 {@code false}，原因写进动作文本与 {@code extra.httpStatus}/{@code extra.outcome}。
 * 是不是拒绝，读的是宿主自己的信封（{@code extra.businessCode}），因为业务失败以 HTTP 200 出行、错误只在
 * 正文里；{@code extra.httpStatus} 仍如实记录线缆上实际发生的事。留 {@code success} 为 null 的写者由列
 * 取默认 {@code 1}，故只有这几行开始改变含义。
 */
@Slf4j
@Component
public class YudaoAiOperateLogInterceptor implements HandlerInterceptor {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final YudaoCallerAuthenticator callerAuthenticator;
    private final OperateLogCommonApi operateLogApi;
    private final DataSource dataSource;
    private volatile JdbcTemplate jdbc;

    public YudaoAiOperateLogInterceptor(YudaoCallerAuthenticator callerAuthenticator,
                                        OperateLogCommonApi operateLogApi,
                                        DataSource dataSource) {
        this.callerAuthenticator = callerAuthenticator;
        this.operateLogApi = operateLogApi;
        this.dataSource = dataSource;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        try {
            if (!"POST".equalsIgnoreCase(request.getMethod())) {
                return;
            }
            Kind kind = Kind.of(pathOf(request));
            if (kind == null) {
                return;
            }
            // The verified token is the only answer to "who"; without one, write nothing and let the
            // runtime answer 401 rather than invent an operator.
            // 「谁」只由已验证的令牌回答；没有令牌就不写行，交给运行时答 401，而不是编一个操作者。
            AuthenticatedSubject subject = callerAuthenticator.authenticate(request);
            if (subject == null) {
                return;
            }
            Long userId = parseLong(subject.subject());
            if (userId == null) {
                return;
            }
            JsonNode body = bodyOf(request);
            String decision = text(body, "decision");
            String conversationId = text(body, "conversationId");
            ConfirmationRow row = kind.token == null ? null : confirmation(kind.token);
            int httpStatus = httpStatusOf(response, ex);
            // The host answers a business failure as HTTP 200 + a body code (GlobalExceptionHandler has no
            // @ResponseStatus), so the wire status alone cannot say whether this request was accepted. The
            // envelope GlobalResponseBodyHandler leaves on the request is where the access log and the
            // bypass trail read it too — no second reading is opened here.
            // 宿主把业务失败答成 HTTP 200 + 正文里的 code（GlobalExceptionHandler 没有 @ResponseStatus），故线缆
            // 状态单独判断不了成败。信封由 GlobalResponseBodyHandler 留在请求上，访问日志与旁路留痕读的也是同一
            // 处 —— 这里不另开口径。
            CommonResult<?> answered = WebFrameworkUtils.getCommonResult(request);
            Integer businessCode = answered == null ? null : answered.getCode();
            boolean refused = httpStatus >= 400 || ex != null || answered != null && answered.isError();

            OperateLogCreateReqDTO log = new OperateLogCreateReqDTO();
            log.setTraceId(TracerUtils.getTraceId());
            log.setUserId(userId);
            log.setUserType(UserTypeEnum.ADMIN.getValue());
            log.setType(SERVER_AI_GOVERNANCE_TYPE);
            log.setSubType(subTypeOf(kind, decision, row));
            log.setBizId(row == null || row.id == null ? 0L : row.id);
            log.setAction(actionOf(kind, row, decision, conversationId, httpStatus, businessCode, refused));
            log.setSuccess(!refused);
            log.setExtra(extraOf(kind, row, decision, conversationId, userId, httpStatus, businessCode,
                    refused));
            log.setRequestMethod(request.getMethod());
            log.setRequestUrl(request.getRequestURI());
            log.setUserIp(notEmpty(ServletUtils.getClientIP(request)));
            log.setUserAgent(notEmpty(ServletUtils.getUserAgent(request)));
            operateLogApi.createOperateLog(log);
        } catch (Throwable writeFailed) {
            // A log line may never fail the request it describes.
            // 一条日志永远不该让它所描述的请求失败。
            log.warn("[afterCompletion] AI 操作日志没能写入，本次请求不受影响：{}", writeFailed.getMessage(), writeFailed);
        }
    }

    private static int httpStatusOf(HttpServletResponse response, Exception ex) {
        // When an interceptor or controller threw, Spring may hand afterCompletion the exception with
        // the response still at 200 — read the refusal off the exception in that case.
        // 当拦截器或控制器抛出时，Spring 交到 afterCompletion 的响应可能还是 200 —— 那就从异常本身读拒绝码。
        if (ex instanceof ResponseStatusException status) {
            return status.getStatusCode().value();
        }
        if (ex instanceof AccessDeniedException) {
            return HttpServletResponse.SC_FORBIDDEN;
        }
        return response.getStatus();
    }

    private String subTypeOf(Kind kind, String decision, ConfirmationRow row) {
        return switch (kind.shape) {
            case CHAT -> SERVER_AI_GOVERNANCE_ASSISTANT_CHAT_SUB_TYPE;
            case RETRY -> SERVER_AI_GOVERNANCE_CONFIRM_RETRY_SUB_TYPE;
            case DECIDE, APPROVE, MY_DECIDE -> declined(decision, row)
                    ? SERVER_AI_GOVERNANCE_CONFIRM_DECLINE_SUB_TYPE
                    : SERVER_AI_GOVERNANCE_CONFIRM_APPROVE_SUB_TYPE;
        };
    }

    private static boolean declined(String decision, ConfirmationRow row) {
        return isDecline(decision) || row != null && "declined".equals(row.status);
    }

    private String actionOf(Kind kind, ConfirmationRow row, String decision, String conversationId,
                            int httpStatus, Integer businessCode, boolean refused) {
        String tool = row == null || row.toolName == null ? "an unknown tool" : row.toolName;
        String card = row == null || row.id == null ? "an unknown card" : "card " + row.id;
        String action = switch (kind.shape) {
            case CHAT -> "assistant conversation turn"
                    + (conversationId == null ? "" : " (conversation " + conversationId + ")");
            case RETRY -> "retried execution for " + tool + " (" + card + ")";
            case DECIDE, APPROVE, MY_DECIDE -> (declined(decision, row) ? "declined" : "approved")
                    + " confirmation for " + tool + " (" + card + ")";
        };
        // The same outcome lands in success and in extra; the text stays readable on its own.
        // 同一个成败落进 success 与 extra；文本本身仍能独立读懂。
        if (httpStatus >= 500) {
            return "attempted " + action + "; failed (HTTP " + httpStatus + ")";
        }
        if (refused) {
            String why = businessCode == null ? "HTTP " + httpStatus : "code " + businessCode;
            return "attempted " + action + "; refused (" + why + ")";
        }
        return action;
    }

    private String extraOf(Kind kind, ConfirmationRow row, String decision, String conversationId,
                           Long userId, int httpStatus, Integer businessCode, boolean refused) {
        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("token", kind.token);
        extra.put("toolName", row == null ? null : row.toolName);
        extra.put("mode", row == null ? null : row.mode);
        extra.put("riskLevel", row == null ? null : row.riskLevel);
        extra.put("decision", decision);
        extra.put("httpStatus", httpStatus);
        // Two codes, the same shape as the bypass trail: httpStatus says what went over the wire,
        // businessCode says what actually happened. Null when the request produced no envelope.
        // 两个码，与旁路留痕同形：httpStatus 说线缆上是什么，businessCode 说实际发生了什么。请求没有产出信封时为 null。
        extra.put("businessCode", businessCode);
        extra.put("outcome", refused ? "refused" : "accepted");
        extra.put("operatorId", row == null ? null : row.operatorId);
        extra.put("operatorTenant", row == null ? null : tenantOf(row.operatorId));
        // The tenant here is the token's, published by the authenticator just above; the log row lands
        // in the caller's tenant, not the initiator's.
        // 这里的租户是令牌租户，由上面的认证器发布；日志行落在调用方租户，而不是发起人租户。
        extra.put("callerTenant", TenantContextHolder.getTenantId());
        extra.put("callerId", userId);
        extra.put("conversationId", conversationId);
        try {
            return JSON.writeValueAsString(extra);
        } catch (Exception unprintable) {
            log.warn("[extraOf] 操作日志的 extra 序列化失败：{}", unprintable.getMessage());
            return null;
        }
    }

    private ConfirmationRow confirmation(String token) {
        try {
            List<Map<String, Object>> rows = jdbc().queryForList(
                    "select id, token, tool_name, mode, risk_level, operator_id, status"
                            + " from confirmation_requests where token = ?", token);
            if (rows.isEmpty()) {
                return null;
            }
            Map<String, Object> row = rows.get(0);
            ConfirmationRow answer = new ConfirmationRow();
            answer.id = asLong(row.get("id"));
            answer.toolName = asText(row.get("tool_name"));
            answer.mode = asText(row.get("mode"));
            answer.riskLevel = asText(row.get("risk_level"));
            answer.operatorId = asText(row.get("operator_id"));
            answer.status = asText(row.get("status"));
            return answer;
        } catch (DataAccessException unreadable) {
            log.warn("[confirmation] 确认行读不出来，日志行仍会写、只是少了工具名：{}", unreadable.getMessage());
            return null;
        }
    }

    private Long tenantOf(String operatorId) {
        Long userId = parseLong(operatorId);
        if (userId == null) {
            return null;
        }
        try {
            List<Long> tenants = jdbc().queryForList(
                    "select tenant_id from system_users where id = ? and deleted = 0", Long.class, userId);
            return tenants.isEmpty() ? null : tenants.get(0);
        } catch (DataAccessException unreadable) {
            log.warn("[tenantOf] 操作者租户读不出来：{}", unreadable.getMessage());
            return null;
        }
    }

    private static JsonNode bodyOf(HttpServletRequest request) {
        try {
            String body = ServletUtils.getBody(request);
            return body == null || body.isBlank() ? null : JSON.readTree(body);
        } catch (Exception unreadable) {
            // Reading the body again is best-effort: the fields it carries are nice-to-have, and some
            // request shapes do not replay.
            // 再读一次请求体是尽力而为：它带的字段只是锦上添花，而且有些请求形状不可重放。
            return null;
        }
    }

    private static boolean isDecline(String decision) {
        if (decision == null) {
            return false;
        }
        String normalized = decision.trim().toLowerCase();
        return "decline".equals(normalized) || "declined".equals(normalized) || "reject".equals(normalized);
    }

    private static String text(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return null;
        }
        String value = node.get(field).asText();
        return value == null || value.isBlank() ? null : value;
    }

    private static Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException notAnId) {
            return null;
        }
    }

    private static Long asLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return parseLong(String.valueOf(value));
    }

    private static String asText(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static String notEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String pathOf(HttpServletRequest request) {
        String path = request.getRequestURI();
        String context = request.getContextPath();
        return context != null && !context.isEmpty() && path.startsWith(context)
                ? path.substring(context.length())
                : path;
    }

    private JdbcTemplate jdbc() {
        JdbcTemplate template = jdbc;
        if (template == null) {
            synchronized (this) {
                template = jdbc;
                if (template == null) {
                    template = new JdbcTemplate(dataSource);
                    jdbc = template;
                }
            }
        }
        return template;
    }

    /** Which of the six registered shapes this request is; anything else is not ours. */
    /** 本次请求是六种登记形状里的哪一种；别的都不是我们的。 */
    record Kind(Shape shape, String token) {

        enum Shape { CHAT, DECIDE, APPROVE, RETRY, MY_DECIDE }

        static Kind of(String path) {
            String[] parts = path.split("/");
            // Chat: /ai/chat and /ai/chat/stream — no token, one line per request.
            // 助手对话：/ai/chat 与 /ai/chat/stream —— 没有 token，一次请求一行。
            if (parts.length == 3 && "ai".equals(parts[1]) && "chat".equals(parts[2])) {
                return new Kind(Shape.CHAT, null);
            }
            if (parts.length == 4 && "ai".equals(parts[1]) && "chat".equals(parts[2])
                    && "stream".equals(parts[3])) {
                return new Kind(Shape.CHAT, null);
            }
            // In-band decision: /ai/confirmations/{token}
            // 带内裁决：/ai/confirmations/{token}
            if (parts.length == 4 && "ai".equals(parts[1]) && "confirmations".equals(parts[2])) {
                return withToken(Shape.DECIDE, parts[3]);
            }
            // Approve-by / retry: /ai/confirmations/{token}/{action}
            // 审批 / 再执行：/ai/confirmations/{token}/{action}
            if (parts.length == 5 && "ai".equals(parts[1]) && "confirmations".equals(parts[2])) {
                if ("approve-by".equals(parts[4])) {
                    return withToken(Shape.APPROVE, parts[3]);
                }
                if ("retry-execution".equals(parts[4])) {
                    return withToken(Shape.RETRY, parts[3]);
                }
                return null;
            }
            // Owner decision: /ai/my/confirmations/{token}/decide
            // 本人裁决：/ai/my/confirmations/{token}/decide
            if (parts.length == 6 && "ai".equals(parts[1]) && "my".equals(parts[2])
                    && "confirmations".equals(parts[3]) && "decide".equals(parts[5])) {
                return withToken(Shape.MY_DECIDE, parts[4]);
            }
            return null;
        }

        private static Kind withToken(Shape shape, String token) {
            return token == null || token.isEmpty() ? null : new Kind(shape, token);
        }
    }

    private static final class ConfirmationRow {
        Long id;
        String toolName;
        String mode;
        String riskLevel;
        String operatorId;
        String status;
    }
}
