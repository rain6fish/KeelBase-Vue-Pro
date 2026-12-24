package cn.iocoder.yudao.module.system.service.user;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.infra.api.config.ConfigApi;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.dal.mysql.user.AdminUserMapper;
import cn.iocoder.yudao.module.system.controller.admin.user.vo.profile.UserProfileUpdatePasswordReqVO;
import cn.iocoder.yudao.module.system.controller.admin.user.vo.user.UserImportExcelVO;
import cn.iocoder.yudao.module.system.controller.admin.user.vo.user.UserImportRespVO;
import cn.iocoder.yudao.module.system.enums.common.SexEnum;
import cn.iocoder.yudao.module.system.mq.producer.user.AdminUserProducer;
import cn.iocoder.yudao.module.system.service.dept.DeptService;
import cn.iocoder.yudao.module.system.service.dept.PostService;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import cn.iocoder.yudao.module.system.service.oauth2.OAuth2TokenService;
import cn.iocoder.yudao.module.system.service.permission.PermissionService;
import cn.iocoder.yudao.module.system.service.permission.RoleService;
import cn.iocoder.yudao.module.system.service.tenant.TenantService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomEmail;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomMobile;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomPojo;
import static cn.iocoder.yudao.module.system.enums.LogRecordConstants.SYSTEM_USER_UPDATE_PASSWORD_SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for three user write endpoints (batch delete, status update, Excel import):
 * asserts real rows in system_operate_log.
 * 用户三个写接口（批量删除、更新状态、Excel 导入）的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({AdminUserServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class AdminUserServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private AdminUserServiceImpl userService;

    @Resource
    private AdminUserMapper userMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private DeptService deptService;
    @MockitoBean
    private PostService postService;
    @MockitoBean
    private PermissionService permissionService;
    @MockitoBean
    private RoleService roleService;
    @MockitoBean
    private PasswordEncoder passwordEncoder;
    @MockitoBean
    private TenantService tenantService;
    @MockitoBean
    private OAuth2TokenService oauth2TokenService;
    @MockitoBean
    private ConfigApi configApi;
    @MockitoBean
    private AdminUserProducer adminUserProducer;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateUserStatus_writesAuditRow() {
        AdminUserDO user = insertUser();
        mockLoginUser();

        userService.updateUserStatus(user.getId(), CommonStatusEnum.DISABLE.getStatus());

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(user.getId(), row.getBizId());
        assertEquals("SYSTEM 用户", row.getType());
        assertEquals("更新用户状态", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertTrue(row.getAction().contains(String.valueOf(user.getId())));
        assertTrue(row.getAction().contains(String.valueOf(CommonStatusEnum.DISABLE.getStatus())));
    }

    @Test
    public void testUpdateUserPassword_doesNotLogEitherPassword() {
        AdminUserDO user = insertUser();
        user.setPassword("OLD-SENTINEL-123");
        userMapper.updateById(user);
        when(passwordEncoder.encode(eq("NEW-SENTINEL-777"))).thenReturn("ENC-SENTINEL-777");
        mockLoginUser();

        userService.updateUserPassword(user.getId(), "NEW-SENTINEL-777");

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(user.getId(), row.getBizId());
        assertEquals("重置用户密码", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertTrue(row.getAction().contains(user.getNickname()));
        assertFalse(row.getAction().contains("OLD-SENTINEL-123"), "action 不得含旧口令: " + row.getAction());
        assertFalse(row.getAction().contains("NEW-SENTINEL-777"), "action 不得含新口令: " + row.getAction());
        assertFalse(row.getAction().contains("ENC-SENTINEL-777"), "action 不得含加密后的口令: " + row.getAction());
        assertFalse(SYSTEM_USER_UPDATE_PASSWORD_SUCCESS.toLowerCase().contains("password"),
                "密码模板不得引用口令字段: " + SYSTEM_USER_UPDATE_PASSWORD_SUCCESS);
    }

    @Test
    public void testUpdateProfilePassword_writesAuditRowWithoutPasswords() {
        AdminUserDO user = insertUser();
        when(passwordEncoder.matches(eq("OLD-SENTINEL-123"), any())).thenReturn(true);
        when(passwordEncoder.encode(eq("NEW-SENTINEL-777"))).thenReturn("ENC-SENTINEL-777");
        mockLoginUser();

        userService.updateUserPassword(user.getId(), new UserProfileUpdatePasswordReqVO()
                .setOldPassword("OLD-SENTINEL-123").setNewPassword("NEW-SENTINEL-777"));

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(user.getId(), row.getBizId());
        assertEquals("SYSTEM 用户", row.getType());
        assertEquals("修改本人登录密码", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(user.getId())));
        assertFalse(row.getAction().contains("OLD-SENTINEL-123"), "action 不得含旧口令: " + row.getAction());
        assertFalse(row.getAction().contains("NEW-SENTINEL-777"), "action 不得含新口令: " + row.getAction());
    }

    @Test
    public void testDeleteUserList_writesOneAuditRowWithCount() {
        AdminUserDO first = insertUser();
        AdminUserDO second = insertUser();
        mockLoginUser();

        userService.deleteUserList(List.of(first.getId(), second.getId()));

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(first.getId(), row.getBizId());
        assertEquals("SYSTEM 用户", row.getType());
        assertEquals("批量删除用户", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertTrue(row.getAction().contains("2"), "action 应写明删除个数: " + row.getAction());
        assertTrue(row.getAction().contains(String.valueOf(first.getId())));
    }

    @Test
    public void testImportUserList_writesOneAuditRowWithCounts() {
        UserImportExcelVO importUser = randomPojo(UserImportExcelVO.class, o -> {
            o.setStatus(CommonStatusEnum.ENABLE.getStatus());
            o.setSex(SexEnum.MALE.getSex());
            o.setEmail(randomEmail());
            o.setMobile(randomMobile());
        });
        when(configApi.getConfigValueByKey(eq(AdminUserServiceImpl.USER_INIT_PASSWORD_KEY)))
                .thenReturn("yudaoyuanma");
        when(passwordEncoder.encode(eq("yudaoyuanma"))).thenReturn("encoded");
        mockLoginUser();

        UserImportRespVO respVO = userService.importUserList(List.of(importUser), false);

        assertEquals(1, respVO.getCreateUsernames().size());
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(Long.valueOf(0L), row.getBizId());
        assertEquals("SYSTEM 用户", row.getType());
        assertEquals("导入用户", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertTrue(row.getAction().contains("1"), "action 应写明导入数量: " + row.getAction());
    }

    private AdminUserDO insertUser() {
        AdminUserDO user = randomPojo(AdminUserDO.class, o -> o
                .setStatus(CommonStatusEnum.ENABLE.getStatus())
                .setSex(SexEnum.MALE.getSex()));
        userMapper.insert(user);
        return user;
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
