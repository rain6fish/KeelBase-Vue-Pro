package cn.iocoder.yudao.module.crm.service.permission;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.crm.controller.admin.permission.vo.CrmPermissionSaveReqVO;
import cn.iocoder.yudao.module.crm.controller.admin.permission.vo.CrmPermissionUpdateReqVO;
import cn.iocoder.yudao.module.crm.dal.dataobject.permission.CrmPermissionDO;
import cn.iocoder.yudao.module.crm.dal.mysql.permission.CrmPermissionMapper;
import cn.iocoder.yudao.module.crm.enums.common.CrmBizTypeEnum;
import cn.iocoder.yudao.module.crm.enums.permission.CrmPermissionLevelEnum;
import cn.iocoder.yudao.module.crm.service.business.CrmBusinessService;
import cn.iocoder.yudao.module.crm.service.contact.CrmContactService;
import cn.iocoder.yudao.module.crm.service.contract.CrmContractService;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Audit behaviour test for the four CRM permission endpoints: asserts real rows in system_operate_log.
 * 四个 CRM 数据权限端点的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({CrmPermissionServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class CrmPermissionServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private CrmPermissionService permissionService;

    @Resource
    private CrmPermissionMapper permissionMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private CrmContactService contactService;
    @MockitoBean
    private CrmBusinessService businessService;
    @MockitoBean
    private CrmContractService contractService;
    @MockitoBean
    private AdminUserApi adminUserApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreatePermission_writesOneAuditRow() {
        CrmPermissionSaveReqVO reqVO = new CrmPermissionSaveReqVO();
        reqVO.setUserId(2048L);
        reqVO.setBizType(CrmBizTypeEnum.CRM_CUSTOMER.getType());
        reqVO.setBizId(100L);
        reqVO.setLevel(CrmPermissionLevelEnum.READ.getLevel());
        mockLoginUser();

        permissionService.createPermission(reqVO, 1024L);

        OperateLogDO row = singleRow();
        assertEquals(Long.valueOf(100L), row.getBizId());
        assertEquals("CRM 数据权限", row.getType());
        assertEquals("创建数据权限", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertTrue(row.getAction().contains("2048"), "action 应写明被授权用户: " + row.getAction());
    }

    @Test
    public void testUpdatePermission_writesOneAuditRow() {
        CrmPermissionDO first = insertPermission(CrmPermissionLevelEnum.READ.getLevel());
        CrmPermissionDO second = insertPermission(CrmPermissionLevelEnum.READ.getLevel());
        CrmPermissionUpdateReqVO reqVO = new CrmPermissionUpdateReqVO();
        reqVO.setIds(List.of(first.getId(), second.getId()));
        reqVO.setBizType(CrmBizTypeEnum.CRM_CUSTOMER.getType());
        reqVO.setBizId(100L);
        reqVO.setLevel(CrmPermissionLevelEnum.WRITE.getLevel());
        mockLoginUser();

        permissionService.updatePermission(reqVO);

        OperateLogDO row = singleRow();
        assertEquals(Long.valueOf(100L), row.getBizId());
        assertEquals("更新数据权限", row.getSubType());
        assertTrue(row.getAction().contains("2"), "action 应写明条数: " + row.getAction());
        assertTrue(row.getAction().contains(String.valueOf(CrmPermissionLevelEnum.WRITE.getLevel())),
                "action 应写明新级别: " + row.getAction());
    }

    @Test
    public void testDeletePermissionBatch_writesOneAuditRow() {
        CrmPermissionDO owner = insertPermission(CrmPermissionLevelEnum.OWNER.getLevel());
        mockLoginUser();

        permissionService.deletePermissionBatch(List.of(owner.getId()), 1024L);

        OperateLogDO row = singleRow();
        assertEquals(owner.getId(), row.getBizId());
        assertEquals("删除数据权限", row.getSubType());
        assertTrue(row.getAction().contains("1"), "action 应写明条数: " + row.getAction());
    }

    @Test
    public void testDeleteSelfPermission_writesOneAuditRow() {
        CrmPermissionDO read = insertPermission(CrmPermissionLevelEnum.READ.getLevel());
        mockLoginUser();

        permissionService.deleteSelfPermission(read.getId(), 1024L);

        OperateLogDO row = singleRow();
        assertEquals(read.getId(), row.getBizId());
        assertEquals("删除自己的数据权限", row.getSubType());
    }

    private CrmPermissionDO insertPermission(Integer level) {
        CrmPermissionDO permission = CrmPermissionDO.builder()
                .bizType(CrmBizTypeEnum.CRM_CUSTOMER.getType())
                .bizId(100L)
                .userId(1024L)
                .level(level)
                .build();
        permissionMapper.insert(permission);
        return permission;
    }

    private OperateLogDO singleRow() {
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        assertEquals(Long.valueOf(1024L), rows.get(0).getUserId());
        return rows.get(0);
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
