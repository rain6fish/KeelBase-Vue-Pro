package cn.iocoder.yudao.module.system.service.permission;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.dept.DeptService;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Set;

import static java.util.stream.Collectors.toSet;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 权限三个授权端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，而不是只断言注解文本。
 * // Permission audit behaviour test: reads actual rows in system_operate_log, proving @LogRecord really persists.
 */
@Import({PermissionServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class PermissionServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private PermissionService permissionService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private RoleService roleService;
    @MockitoBean
    private MenuService menuService;
    @MockitoBean
    private DeptService deptService;
    @MockitoBean
    private AdminUserService userService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testThreeEndpoints_writeOneAuditRowEach() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());

        // 调用三个端点对应的 service 方法
        permissionService.assignRoleMenu(5L, Set.of(1L, 2L, 3L));
        permissionService.assignRoleDataScope(5L, 1, Set.of(10L));
        permissionService.assignUserRole(7L, Set.of(2L));

        // 断言 system_operate_log 真的落了三行
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(3, rows.size());
        assertEquals(Set.of(5L, 7L), rows.stream().map(OperateLogDO::getBizId).collect(toSet()));
        rows.forEach(row -> {
            assertEquals("SYSTEM 权限", row.getType());
            assertEquals(Long.valueOf(1024L), row.getUserId());
            assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
            assertTrue(row.getAction().contains(String.valueOf(row.getBizId())),
                    "action 应包含业务编号: " + row.getAction());
        });
        assertEquals(Set.of("分配角色菜单", "分配角色数据权限", "分配用户角色"),
                rows.stream().map(OperateLogDO::getSubType).collect(toSet()));
    }

}
