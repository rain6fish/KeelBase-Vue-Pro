// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * <p>Keeps an approval confirmation inside the tenant that proposed it. The runtime's
 * {@code claimApproval} condition is token, status and mode only — it never asks who is answering or
 * which tenant they belong to — so a tenant-1 administrator could approve and execute a tenant-121
 * proposal (measured 2026-12-29, Q-21). This guard closes that path without changing the runtime's
 * protocol identity: the row's operator is looked up in the host's own {@code system_users}, and the
 * caller's tenant must equal the operator's tenant.
 *
 * <p>Only {@code approval} rows are checked. An {@code immediate} row is answered by its own operator
 * (the runtime compares ids), and a missing row is left to the runtime's 404. The check fails closed:
 * an unreadable operator, an unreadable tenant, or a tenantless caller is refused rather than allowed.
 *
 * <p>What this does <b>not</b> do: the administrator's global {@code GET /ai/confirmations} queue still
 * shows other tenants' cards. Its use is audit visibility; acting on them is what this guard refuses.
 *
 * 把审批确认关在发起它的租户里。运行时 {@code claimApproval} 的条件只有 token、状态与 mode——不问谁在回答、
 * 也不问他属于哪个租户——故租户 1 的管理员可以批准并执行租户 121 的提案（2026-12-29 Q-21 实测）。本守卫不改
 * 运行时的协议身份：拿行上的 operator 去宿主自己的 {@code system_users} 查租户，要求调用方租户等于它。
 *
 * <p>只查 {@code approval} 行：{@code immediate} 行由本人裁决（运行时比 id），不存在的行交给运行时的 404。
 * 读不出 operator、读不出租户、或调用方没有租户时，一律拒绝而不是放行。
 *
 * <p>它**不**做的事：管理员的全量 {@code GET /ai/confirmations} 队列仍能看到别租户的卡——那是审计可见性；
 * 本守卫拒绝的是**对它动手**。
 */
@Slf4j
@Component
public class YudaoConfirmationTenantGuard implements HandlerInterceptor {

    private final YudaoCallerAuthenticator callerAuthenticator;
    private final DataSource dataSource;
    private volatile JdbcTemplate jdbc;

    public YudaoConfirmationTenantGuard(YudaoCallerAuthenticator callerAuthenticator, DataSource dataSource) {
        this.callerAuthenticator = callerAuthenticator;
        this.dataSource = dataSource;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String token = approvalToken(pathOf(request));
        if (token == null) {
            return true;
        }
        // Publish the verified token's tenant before reading it, exactly as the runtime's own path does.
        // 先发布已验证令牌的租户，再读它——与运行时自己的路径同一步。
        callerAuthenticator.authenticate(request);

        Map<String, Object> row;
        try {
            List<Map<String, Object>> rows = jdbc().queryForList(
                    "select operator_id, mode from confirmation_requests where token = ?", token);
            if (rows.isEmpty()) {
                return true;
            }
            row = rows.get(0);
        } catch (DataAccessException unreadable) {
            log.warn("[preHandle] 审批行读不出来，拒绝跨租户风险：{}", unreadable.getMessage());
            throw refused("the confirmation row could not be read");
        }
        if (!"approval".equals(String.valueOf(row.get("mode")))) {
            // Immediate rows belong to their operator; the runtime's claim compares ids.
            // immediate 行属于操作者本人，运行时的认领会比对 id。
            return true;
        }
        Long operatorTenant = tenantOf(String.valueOf(row.get("operator_id")));
        Long callerTenant = TenantContextHolder.getTenantId();
        if (operatorTenant == null || callerTenant == null || !operatorTenant.equals(callerTenant)) {
            throw refused("this confirmation belongs to another tenant");
        }
        return true;
    }

    private Long tenantOf(String operatorId) {
        if (operatorId == null) {
            return null;
        }
        long userId;
        try {
            userId = Long.parseLong(operatorId);
        } catch (NumberFormatException notAnId) {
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

    private static ResponseStatusException refused(String reason) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, reason);
    }

    /** The token of an approval action, or {@code null} for any other path. */
    private static String approvalToken(String path) {
        String[] parts = path.split("/");
        if (parts.length != 5 || !"ai".equals(parts[1]) || !"confirmations".equals(parts[2])) {
            return null;
        }
        if (!"approve-by".equals(parts[4]) && !"retry-execution".equals(parts[4])) {
            return null;
        }
        return parts[3].isEmpty() ? null : parts[3];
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
}
