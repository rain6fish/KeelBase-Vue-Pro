package cn.iocoder.yudao.module.system.service.tenant;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.controller.admin.tenant.vo.tenant.TenantSaveReqVO;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.dataobject.tenant.TenantPackageDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.dal.mysql.tenant.TenantMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import cn.iocoder.yudao.module.system.service.permission.MenuService;
import cn.iocoder.yudao.module.system.service.permission.PermissionService;
import cn.iocoder.yudao.module.system.service.permission.RoleService;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 租户创建的业务审计行为测试：断言 {@code system_operate_log} 真落行，且这行指向租户本身而不是初始化出来的角色。
 * // Audit behaviour test for tenant create: the row must point at the tenant, not at the role it initialises.
 */
@Import({TenantServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class TenantServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private TenantServiceImpl tenantService;

    @Resource
    private TenantMapper tenantMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private TenantPackageService tenantPackageService;
    @MockitoBean
    private AdminUserService userService;
    @MockitoBean
    private RoleService roleService;
    @MockitoBean
    private MenuService menuService;
    @MockitoBean
    private PermissionService permissionService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateTenant_writesOneAuditRowForTheTenant() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
        // 套餐与初始化出来的角色/用户走 Mock，保证只有租户这一行审计
        long packageId = 10L;
        when(tenantPackageService.validTenantPackage(packageId)).thenReturn(
                new TenantPackageDO().setId(packageId).setName("标准套餐").setMenuIds(Set.of(1L, 2L)));
        when(roleService.createRole(any(), any())).thenReturn(20L);
        when(userService.createUser(any())).thenReturn(30L);

        // 调用 create 端点对应的 service 方法
        TenantSaveReqVO reqVO = new TenantSaveReqVO();
        reqVO.setName("审计租户");
        reqVO.setContactName("张三");
        reqVO.setStatus(CommonStatusEnum.ENABLE.getStatus());
        reqVO.setPackageId(packageId);
        reqVO.setExpireTime(LocalDateTime.now().plusYears(1));
        reqVO.setAccountCount(10);
        reqVO.setUsername("audit-admin");
        reqVO.setPassword("123456");
        Long tenantId = tenantService.createTenant(reqVO);

        // 断言 system_operate_log 只落了一行，且指向租户而非角色
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(tenantId, row.getBizId());
        assertEquals(tenantMapper.selectById(tenantId).getId(), row.getBizId());
        assertEquals("SYSTEM 租户", row.getType());
        assertNotEquals("SYSTEM 角色", row.getType());
        assertEquals("创建租户", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertTrue(row.getAction().contains("审计租户"), "action 应包含租户名: " + row.getAction());
        assertTrue(row.getAction().contains(String.valueOf(packageId)),
                "action 应包含套餐编号: " + row.getAction());
    }

}
