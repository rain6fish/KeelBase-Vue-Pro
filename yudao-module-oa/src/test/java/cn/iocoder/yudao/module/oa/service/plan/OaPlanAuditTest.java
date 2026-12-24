package cn.iocoder.yudao.module.oa.service.plan;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.oa.controller.admin.plan.vo.OaPlanSaveReqVO;
import cn.iocoder.yudao.module.oa.dal.mysql.plan.OaPlanMapper;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Audit behaviour test for the plan create/update/delete endpoints: asserts real rows in system_operate_log.
 * 工作计划建改删三个写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({OaPlanServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaPlanAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private OaPlanService planService;

    @Resource
    private OaPlanMapper planMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private AdminUserApi adminUserApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateUpdateDeletePlan_writeThreeAuditRows() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());

        OaPlanSaveReqVO createReqVO = new OaPlanSaveReqVO().setType(1).setStatus(1)
                .setTitle("季度工作计划").setContent("完成审计整改")
                .setStartTime(LocalDateTime.now()).setEndTime(LocalDateTime.now().plusDays(1));
        Long planId = planService.createPlan(createReqVO);
        planService.updatePlan(new OaPlanSaveReqVO().setId(planId).setType(1).setStatus(1)
                .setTitle("季度工作计划 V2").setContent("完成审计整改")
                .setStartTime(LocalDateTime.now()).setEndTime(LocalDateTime.now().plusDays(1)), LOGIN_USER_ID);
        planService.deletePlan(planId, LOGIN_USER_ID);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(3, rows.size());
        rows.forEach(row -> {
            assertEquals("OA 工作计划", row.getType());
            assertEquals(planId, row.getBizId());
            assertEquals(LOGIN_USER_ID, row.getUserId());
        });
    }

}
