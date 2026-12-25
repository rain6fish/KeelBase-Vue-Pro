package cn.iocoder.yudao.module.mes.service.wm;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mes.controller.admin.wm.stocktaking.plan.vo.MesWmStockTakingPlanSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.wm.stocktaking.plan.vo.param.MesWmStockTakingPlanParamSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.wm.stocktaking.task.vo.MesWmStockTakingTaskSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.wm.stocktaking.task.MesWmStockTakingTaskDO;
import cn.iocoder.yudao.module.mes.dal.mysql.wm.stocktaking.task.MesWmStockTakingTaskMapper;
import cn.iocoder.yudao.module.mes.enums.wm.MesWmStockTakingTaskStatusEnum;
import cn.iocoder.yudao.module.mes.service.wm.materialstock.MesWmMaterialStockService;
import cn.iocoder.yudao.module.mes.service.wm.stocktaking.plan.MesWmStockTakingPlanParamServiceImpl;
import cn.iocoder.yudao.module.mes.service.wm.stocktaking.plan.MesWmStockTakingPlanServiceImpl;
import cn.iocoder.yudao.module.mes.service.wm.stocktaking.task.MesWmStockTakingTaskLineService;
import cn.iocoder.yudao.module.mes.service.wm.stocktaking.task.MesWmStockTakingTaskResultService;
import cn.iocoder.yudao.module.mes.service.wm.stocktaking.task.MesWmStockTakingTaskServiceImpl;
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

import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomPojo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Wm stock-taking audit behaviour test: reads the actual rows in {@code system_operate_log},
 * proving the {@code @LogRecord} annotations on plans, plan params and tasks really persist.
 *
 * 仓储盘点业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明盘点方案、方案参数与盘点任务上的 {@code @LogRecord} 真的落库。
 */
@Import({MesWmStockTakingPlanServiceImpl.class, MesWmStockTakingPlanParamServiceImpl.class,
        MesWmStockTakingTaskServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class MesWmStockTakingAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private MesWmStockTakingPlanServiceImpl stockTakingPlanService;

    @Resource
    private MesWmStockTakingPlanParamServiceImpl stockTakingPlanParamService;

    @Resource
    private MesWmStockTakingTaskServiceImpl stockTakingTaskService;

    @Resource
    private MesWmStockTakingTaskMapper stockTakingTaskMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private MesWmMaterialStockService materialStockService;
    @MockitoBean
    private MesWmStockTakingTaskLineService stockTakingTaskLineService;
    @MockitoBean
    private MesWmStockTakingTaskResultService stockTakingTaskResultService;
    @MockitoBean
    private AdminUserApi adminUserApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreatePlanThenParam_writesTwoAuditRows() {
        login();

        MesWmStockTakingPlanSaveReqVO planReqVO = new MesWmStockTakingPlanSaveReqVO();
        planReqVO.setCode("SP-" + System.nanoTime());
        planReqVO.setType(1);
        Long planId = stockTakingPlanService.createStockTakingPlan(planReqVO);

        MesWmStockTakingPlanParamSaveReqVO paramReqVO = new MesWmStockTakingPlanParamSaveReqVO();
        paramReqVO.setPlanId(planId);
        paramReqVO.setType(1);
        Long paramId = stockTakingPlanParamService.createStockTakingPlanParam(paramReqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(2, rows.size());
        OperateLogDO planRow = rows.stream().filter(r -> "创建盘点方案".equals(r.getSubType())).findFirst().orElseThrow();
        assertEquals("MES 盘点方案", planRow.getType());
        assertEquals(planId, planRow.getBizId());
        assertEquals(LOGIN_USER_ID, planRow.getUserId());
        OperateLogDO paramRow = rows.stream().filter(r -> "创建盘点方案参数".equals(r.getSubType())).findFirst().orElseThrow();
        assertEquals("MES 盘点方案参数", paramRow.getType());
        assertEquals(paramId, paramRow.getBizId());
    }

    @Test
    public void testCreateStockTakingTask_writesOneAuditRow() {
        login();

        MesWmStockTakingTaskSaveReqVO reqVO = new MesWmStockTakingTaskSaveReqVO();
        reqVO.setCode("ST-" + System.nanoTime());
        reqVO.setUserId(7L);
        Long taskId = stockTakingTaskService.createStockTakingTask(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 盘点任务", row.getType());
        assertEquals("创建盘点任务", row.getSubType());
        assertEquals(taskId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(taskId)));
    }

    @Test
    public void testCancelStockTakingTask_writesOneAuditRow() {
        login();

        MesWmStockTakingTaskDO task = randomPojo(MesWmStockTakingTaskDO.class, o ->
                o.setStatus(MesWmStockTakingTaskStatusEnum.PREPARE.getStatus()));
        stockTakingTaskMapper.insert(task);
        Long taskId = task.getId();

        stockTakingTaskService.cancelStockTakingTask(taskId);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 盘点任务", row.getType());
        assertEquals("取消盘点任务", row.getSubType());
        assertEquals(taskId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
