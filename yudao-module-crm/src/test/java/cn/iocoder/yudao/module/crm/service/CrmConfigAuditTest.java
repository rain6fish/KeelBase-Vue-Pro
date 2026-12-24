package cn.iocoder.yudao.module.crm.service;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.crm.controller.admin.business.vo.status.CrmBusinessStatusSaveReqVO;
import cn.iocoder.yudao.module.crm.controller.admin.performance.vo.config.CrmPerformanceConfigSaveReqVO;
import cn.iocoder.yudao.module.crm.enums.common.CrmBizTypeEnum;
import cn.iocoder.yudao.module.crm.enums.performance.CrmPerformanceConfigObjectTypeEnum;
import cn.iocoder.yudao.module.crm.service.business.CrmBusinessService;
import cn.iocoder.yudao.module.crm.service.business.CrmBusinessStatusServiceImpl;
import cn.iocoder.yudao.module.crm.service.performance.CrmPerformanceConfigServiceImpl;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;

/**
 * CRM 商机状态与业绩目标配置六条写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 *
 * Audit behaviour test for the six CRM business-status and performance-config writes:
 * asserts real rows in system_operate_log.
 */
@Import({CrmBusinessStatusServiceImpl.class, CrmPerformanceConfigServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class CrmConfigAuditTest extends BaseDbUnitTest {

    @Resource
    private CrmBusinessStatusServiceImpl businessStatusService;
    @Resource
    private CrmPerformanceConfigServiceImpl performanceConfigService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private CrmBusinessService businessService;
    @MockitoBean
    private DeptApi deptApi;
    @MockitoBean
    private AdminUserApi adminUserApi;

    @BeforeEach
    public void stubBusinessCount() {
        lenient().when(businessService.getBusinessCountByStatusTypeId(anyLong())).thenReturn(0L);
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testBusinessStatusLifecycle_writesThreeRows() {
        mockLoginUser();

        Long id = businessStatusService.createBusinessStatus(businessStatus("stage-a"));
        businessStatusService.updateBusinessStatus(businessStatus("stage-b").setId(id));
        businessStatusService.deleteBusinessStatusType(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(3, rows.size());
        assertEquals(Set.of("创建商机状态", "更新商机状态", "删除商机状态"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("stage-b")));
        assertTrue(rows.stream().allMatch(row -> row.getAction().contains("阶段一(50%)")),
                "action 应含阶段名与赢单率: " + rows);
        assertNull(businessStatusService.getBusinessStatusType(id));
    }

    @Test
    public void testPerformanceConfigLifecycle_writesThreeRows() {
        mockLoginUser();

        Long id = performanceConfigService.createPerformanceConfig(performanceConfig(2026));
        performanceConfigService.updatePerformanceConfig(performanceConfig(2027).setId(id));
        performanceConfigService.deletePerformanceConfig(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(3, rows.size());
        assertEquals(Set.of("创建业绩目标配置", "更新业绩目标配置", "删除业绩目标配置"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("2027")),
                "action 应含年份: " + rows);
    }

    private static CrmBusinessStatusSaveReqVO businessStatus(String name) {
        CrmBusinessStatusSaveReqVO.Status status = new CrmBusinessStatusSaveReqVO.Status();
        status.setName("阶段一");
        status.setPercent(new BigDecimal("50"));
        return new CrmBusinessStatusSaveReqVO().setName(name).setStatuses(List.of(status));
    }

    private static CrmPerformanceConfigSaveReqVO performanceConfig(int year) {
        return new CrmPerformanceConfigSaveReqVO()
                .setObjectType(CrmPerformanceConfigObjectTypeEnum.DEPT.getObjectType())
                .setObjectId(10L)
                .setYear(year)
                .setBizType(CrmBizTypeEnum.CRM_CUSTOMER.getType());
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
