// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.module.system.dal.dataobject.permission.RoleDO;
import cn.iocoder.yudao.module.system.service.permission.PermissionService;
import cn.iocoder.yudao.module.system.service.permission.RoleService;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * <p>Who counts as an administrator: the seed id, Yudao's super administrator, and — since 2026-12-29 —
 * a {@code tenant_admin} while a tenant is in context. That last clause is what keeps a tenant's own R4
 * cards approvable after the cross-tenant path is closed; without a tenant in context it stays false, so
 * the governed tool path does not hand the exemption out.
 *
 * 谁算管理员：种子 id、芋道超管，以及自 2026-12-29 起「上下文里有租户时的 {@code tenant_admin}」。最后这一条正是
 * 跨租户路径关掉后、租户自己的 R4 卡仍有人可批的原因；没有租户上下文时它仍为假，故受治理的工具路径不会把豁免发出去。
 */
class YudaoAdministratorTest {

    private PermissionService permissions;
    private RoleService roles;
    private YudaoAdministrator administrator;

    @BeforeEach
    void setUp() {
        permissions = mock(PermissionService.class);
        roles = mock(RoleService.class);
        administrator = new YudaoAdministrator(permissions, roles);
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    @Test
    void theSeedAdministratorIsAnAdministrator() {
        assertTrue(administrator.isAdmin(1L));
    }

    @Test
    void aSuperAdministratorRoleIsAnAdministrator() {
        when(permissions.getUserRoleIdListByUserId(200L)).thenReturn(Set.of(1L));
        when(roles.hasAnySuperAdmin(Set.of(1L))).thenReturn(true);

        assertTrue(administrator.isAdmin(200L));
    }

    @Test
    void aTenantAdministratorCountsInsideItsTenant() {
        TenantContextHolder.setTenantId(121L);
        when(permissions.getUserRoleIdListByUserId(110L)).thenReturn(Set.of(109L));
        when(roles.hasAnySuperAdmin(Set.of(109L))).thenReturn(false);
        when(roles.getRoleList(Set.of(109L))).thenReturn(List.of(role(109L, "tenant_admin")));

        assertTrue(administrator.isAdmin(110L));
    }

    @Test
    void aTenantAdministratorDoesNotCountWithoutATenant() {
        when(permissions.getUserRoleIdListByUserId(110L)).thenReturn(Set.of(109L));
        when(roles.hasAnySuperAdmin(Set.of(109L))).thenReturn(false);

        assertFalse(administrator.isAdmin(110L));
    }

    @Test
    void anOrdinaryRoleIsNotAnAdministrator() {
        TenantContextHolder.setTenantId(121L);
        when(permissions.getUserRoleIdListByUserId(111L)).thenReturn(Set.of(110L));
        when(roles.hasAnySuperAdmin(Set.of(110L))).thenReturn(false);
        when(roles.getRoleList(Set.of(110L))).thenReturn(List.of(role(110L, "common")));

        assertFalse(administrator.isAdmin(111L));
    }

    @Test
    void anUnreadableRoleListNarrows() {
        when(permissions.getUserRoleIdListByUserId(300L)).thenThrow(new IllegalStateException("no tenant"));

        assertFalse(administrator.isAdmin(300L));
    }

    private static RoleDO role(Long id, String code) {
        RoleDO role = new RoleDO();
        role.setId(id);
        role.setCode(code);
        return role;
    }
}
