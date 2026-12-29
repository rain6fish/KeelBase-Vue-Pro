// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import java.sql.Connection;
import java.sql.Statement;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.server.ResponseStatusException;

/**
 * <p>The approval path is tenant-bound: a caller may answer only a row whose operator belongs to the
 * caller's tenant. These readings pin the wall Q-21 measured the absence of on 2026-12-29 — a tenant-1
 * administrator approving a tenant-121 proposal executed for real. The immediate rows, unknown tokens
 * and non-approval actions stay with the runtime, whose own claim answers them.
 *
 * 审批路径与租户绑定：调用方只能回答「操作者属于调用方租户」的行。这些读数钉住 Q-21 在 2026-12-29 实测到
 * 缺失的那道墙——租户 1 管理员批准租户 121 的提案并真执行。immediate 行、未知 token 与非审批动作仍交给
 * 运行时，由它自己的认领回答。
 */
class YudaoConfirmationTenantGuardTest {

    private DataSource dataSource;
    private YudaoConfirmationTenantGuard guard;

    @BeforeEach
    void setUp() throws Exception {
        dataSource = new DriverManagerDataSource("jdbc:h2:mem:confirmationtenant;DB_CLOSE_DELAY=-1", "sa", "");
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("drop all objects");
            statement.execute("create table confirmation_requests (token varchar(64) primary key,"
                    + " operator_id varchar(64), mode varchar(32), status varchar(32))");
            statement.execute("create table system_users (id bigint primary key, tenant_id bigint,"
                    + " deleted smallint default 0)");
            statement.execute("insert into system_users (id, tenant_id, deleted) values"
                    + " (1, 1, 0), (111, 121, 0), (9003, 1, 1)");
            statement.execute("insert into confirmation_requests (token, operator_id, mode, status) values"
                    + " ('cross', '111', 'approval', 'pending'),"
                    + " ('same', '111', 'approval', 'pending'),"
                    + " ('retry', '111', 'approval', 'approved'),"
                    + " ('immediate', '111', 'immediate', 'pending'),"
                    + " ('deleted-op', '9003', 'approval', 'pending'),"
                    + " ('ghost', '999', 'approval', 'pending')");
        }
        guard = new YudaoConfirmationTenantGuard(mock(YudaoCallerAuthenticator.class), dataSource);
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    @Test
    void anotherTenantsApprovalIsRefused() {
        TenantContextHolder.setTenantId(1L);

        ResponseStatusException refused = assertThrows(ResponseStatusException.class,
                () -> handle("POST", "/ai/confirmations/cross/approve-by"));
        assertEquals(HttpStatus.FORBIDDEN, refused.getStatusCode());
    }

    @Test
    void theSameTenantsApprovalPasses() {
        TenantContextHolder.setTenantId(121L);

        assertDoesNotThrow(() -> handle("POST", "/ai/confirmations/same/approve-by"));
    }

    @Test
    void aRetryIsCheckedTheSameWay() {
        TenantContextHolder.setTenantId(1L);

        assertThrows(ResponseStatusException.class,
                () -> handle("POST", "/ai/confirmations/retry/retry-execution"));
    }

    @Test
    void anImmediateRowIsLeftToTheRuntime() {
        TenantContextHolder.setTenantId(1L);

        assertDoesNotThrow(() -> handle("POST", "/ai/confirmations/immediate/approve-by"));
    }

    @Test
    void anUnknownTokenIsLeftToTheRuntime() {
        TenantContextHolder.setTenantId(1L);

        assertDoesNotThrow(() -> handle("POST", "/ai/confirmations/nope/approve-by"));
    }

    @Test
    void aTenantlessCallerIsRefused() {
        TenantContextHolder.clear();

        assertThrows(ResponseStatusException.class,
                () -> handle("POST", "/ai/confirmations/cross/approve-by"));
    }

    @Test
    void anOperatorThatCannotBeResolvedIsRefused() {
        TenantContextHolder.setTenantId(1L);

        assertThrows(ResponseStatusException.class,
                () -> handle("POST", "/ai/confirmations/deleted-op/approve-by"));
        assertThrows(ResponseStatusException.class,
                () -> handle("POST", "/ai/confirmations/ghost/approve-by"));
    }

    @Test
    void aReadIsNotChecked() {
        TenantContextHolder.setTenantId(1L);

        assertDoesNotThrow(() -> handle("GET", "/ai/confirmations/cross/approve-by"));
    }

    private boolean handle(String method, String path) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        return guard.preHandle(request, new MockHttpServletResponse(), new Object());
    }
}
