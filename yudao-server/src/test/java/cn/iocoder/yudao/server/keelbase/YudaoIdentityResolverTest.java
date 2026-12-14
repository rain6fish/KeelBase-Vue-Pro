// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cn.com.keelbase.runtime.identity.IdentityEvidence;
import cn.com.keelbase.runtime.identity.Principal;
import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import cn.iocoder.yudao.module.system.service.permission.PermissionService;
import cn.iocoder.yudao.module.system.service.permission.RoleService;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Two tenants, two users: the identity seam must answer with the values on the request, not with a
 * constant. The directory below is tenant-scoped the way the host's is — a row is visible only under
 * its own tenant — so a resolver that pinned tenant 1 (or collapsed roles by {@code userId == 1})
 * would answer the wrong person, and each assertion below would catch it.
 *
 * <p>The tenant reaches the resolver through {@code TenantContextHolder}, which the framework fills
 * from the request; the caller reaches it through the evidence's verified subject. Both are read, not
 * declared here.
 *
 * 两租户、两用户：身份这条缝必须回答**请求上的值**，而不是一个常量。下面的名录与宿主一样按租户收束——
 * 一行只在自己的租户下可见——故一个把租户钉在 1（或按 {@code userId == 1} 塌缩角色）的解析器会答错人，
 * 下面每条断言都能把它抓出来。
 *
 * <p>租户经 {@code TenantContextHolder} 到达解析器（框架从请求填充）；调用方经证据里的已验证主体到达。
 * 两者都是**读到的**，不是这里声明的。
 */
class YudaoIdentityResolverTest {

    private static final long TENANT_ONE = 1L;
    private static final long TENANT_TWO = 123L;
    private static final long USER_ONE = 42L;
    private static final long USER_TWO = 243L;
    private static final long ROLE_PLAIN = 5L;
    private static final long ROLE_SUPER = 9L;

    private final AdminUserApi adminUsers = mock(AdminUserApi.class);
    private final PermissionService permissions = mock(PermissionService.class);
    private final RoleService roles = mock(RoleService.class);
    private final AtomicLong tenantSeenByDirectory = new AtomicLong();

    private YudaoIdentityResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new YudaoIdentityResolver(adminUsers, new YudaoAdministrator(permissions, roles));
        // Each user row lives in one tenant only; every lookup records the tenant the resolver chose.
        // 每个用户行只属于一个租户；每次查询都记下解析器所选的那个租户。
        when(adminUsers.getUser(USER_ONE)).thenAnswer(call -> {
            tenantSeenByDirectory.set(currentTenant());
            return currentTenant() == TENANT_ONE ? user(USER_ONE) : null;
        });
        when(adminUsers.getUser(USER_TWO)).thenAnswer(call -> {
            tenantSeenByDirectory.set(currentTenant());
            return currentTenant() == TENANT_TWO ? user(USER_TWO) : null;
        });
        when(permissions.getUserRoleIdListByUserId(USER_ONE)).thenReturn(Set.of(ROLE_PLAIN));
        when(permissions.getUserRoleIdListByUserId(USER_TWO)).thenReturn(Set.of(ROLE_SUPER));
        when(roles.hasAnySuperAdmin(Set.of(ROLE_PLAIN))).thenReturn(false);
        when(roles.hasAnySuperAdmin(Set.of(ROLE_SUPER))).thenReturn(true);
    }

    @AfterEach
    void clearTenant() {
        TenantContextHolder.clear();
    }

    @Test
    void twoTenantsTwoUsersEachAnswerWithTheirOwnRequestValues() {
        Principal first = resolveAs(TENANT_ONE, USER_ONE);
        Principal second = resolveAs(TENANT_TWO, USER_TWO);

        // userId() is the local id; subject() carries the runtime's local: prefix around it.
        // userId() 是本地 id；subject() 在它外面带运行时的 local: 前缀。
        assertEquals(String.valueOf(USER_ONE), first.userId());
        assertEquals(Principal.ROLE_USER, first.role());
        assertEquals(String.valueOf(USER_TWO), second.userId());
        // The second user is an administrator because the host's role table says so, not because the
        // id happens to be 1. / 第二个人是管理员，因为宿主角色表这么说，而不是因为 id 恰好是 1。
        assertEquals(Principal.ROLE_ADMIN, second.role());
    }

    @Test
    void theTenantReachingTheDirectoryIsTheRequests() {
        resolveAs(TENANT_TWO, USER_TWO);

        assertEquals(TENANT_TWO, tenantSeenByDirectory.get(),
                "the directory read must run under the request's tenant, not a constant");
    }

    @Test
    void aCallerOfAnotherTenantIsNotResolvedUnderTenantOne() {
        // USER_ONE exists only in tenant 1. A request authenticated under tenant 2 that names it must
        // not be widened to tenant 1: the failure direction is a refusal, never a fallback.
        // USER_ONE 只存在于租户 1。一个在租户 2 下认证、却点了它名字的请求**不得**被放宽到租户 1：
        // 失败的方向是拒绝，绝不是回落。
        TenantContextHolder.setTenantId(TENANT_TWO);

        ResponseStatusException refused = assertThrows(ResponseStatusException.class,
                () -> resolver.resolve(evidence(USER_ONE)));

        assertEquals(HttpStatus.FORBIDDEN, refused.getStatusCode());
        assertEquals(TENANT_TWO, tenantSeenByDirectory.get(),
                "the refusal must come from reading tenant 2, not from falling back to tenant 1");
    }

    @Test
    void theSeedTenantIsOnlyTheFallbackForARequestWithNone() {
        TenantContextHolder.clear();
        assertEquals(1L, YudaoCallerTenant.current(), "nothing on the request => the declared fallback");
        assertFalse(YudaoCallerTenant.isRead());

        TenantContextHolder.setTenantId(TENANT_TWO);
        assertEquals(TENANT_TWO, YudaoCallerTenant.current(), "the request's value wins");
        assertTrue(YudaoCallerTenant.isRead());
    }

    private Principal resolveAs(long tenant, long subject) {
        TenantContextHolder.setTenantId(tenant);
        return resolver.resolve(evidence(subject));
    }

    private static IdentityEvidence evidence(long subject) {
        return IdentityEvidence.ofAuthenticatedSubject(String.valueOf(subject), null);
    }

    private static AdminUserRespDTO user(long id) {
        AdminUserRespDTO dto = new AdminUserRespDTO();
        dto.setId(id);
        return dto;
    }

    private static long currentTenant() {
        Long tenant = TenantContextHolder.getTenantId();
        return tenant == null ? -1L : tenant;
    }
}
