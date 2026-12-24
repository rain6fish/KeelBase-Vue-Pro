package cn.iocoder.yudao.module.crm.service.customer;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.crm.controller.admin.customer.vo.limitconfig.CrmCustomerLimitConfigSaveReqVO;
import cn.iocoder.yudao.module.crm.dal.dataobject.customer.CrmCustomerLimitConfigDO;
import cn.iocoder.yudao.module.crm.dal.mysql.customer.CrmCustomerLimitConfigMapper;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for the customer limit-config update: the action carries how many users and
 * departments the rule applies to, not the member lists themselves.
 * 客户限制配置更新的审计行为测试：action 只记适用人数与部门数，不铺开名单。
 */
@Import({CrmCustomerLimitConfigServiceImpl.class, OperateLogServiceImpl.class,
        OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class CrmCustomerLimitConfigAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private CrmCustomerLimitConfigService customerLimitConfigService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private CrmCustomerLimitConfigMapper customerLimitConfigMapper;
    @MockitoBean
    private DeptApi deptApi;
    @MockitoBean
    private AdminUserApi adminUserApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateLimitConfig_recordsCountsOnly() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());

        CrmCustomerLimitConfigDO config = new CrmCustomerLimitConfigDO().setId(3001L).setType(1)
                .setUserIds(List.of(1L, 2L, 3L)).setDeptIds(List.of(10L));
        when(customerLimitConfigMapper.selectById(3001L)).thenReturn(config);

        CrmCustomerLimitConfigSaveReqVO reqVO = new CrmCustomerLimitConfigSaveReqVO().setId(3001L).setType(1)
                .setMaxCount(5).setDealCountEnabled(true);
        reqVO.setUserIds(List.of(1L, 2L, 3L));
        reqVO.setDeptIds(List.of(10L));

        customerLimitConfigService.updateCustomerLimitConfig(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size(), "应恰好落一条审计行");
        OperateLogDO row = rows.get(0);
        assertEquals(Long.valueOf(3001L), row.getBizId());
        assertEquals("CRM 客户限制配置", row.getType());
        assertTrue(row.getAction().contains("适用用户【3】人、部门【1】个"), "action 应写明人数与部门数: " + row.getAction());
        assertFalse(row.getAction().contains("userIds"), "action 不得铺开名单: " + row.getAction());
    }

}
