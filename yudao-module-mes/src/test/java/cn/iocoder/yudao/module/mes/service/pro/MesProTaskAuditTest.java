package cn.iocoder.yudao.module.mes.service.pro;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.process.MesProRouteProcessSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.task.vo.MesProTaskIssueSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.task.vo.MesProTaskSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.task.MesProTaskDO;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.task.MesProTaskMapper;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.workorder.MesProWorkOrderDO;
import cn.iocoder.yudao.module.mes.service.md.autocode.MesMdAutoCodeRecordService;
import cn.iocoder.yudao.module.mes.service.md.item.MesMdItemService;
import cn.iocoder.yudao.module.mes.service.md.unitmeasure.MesMdUnitMeasureService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationService;
import cn.iocoder.yudao.module.mes.service.pro.process.MesProProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessServiceImpl;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProductService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteService;
import cn.iocoder.yudao.module.mes.service.pro.task.MesProTaskIssueServiceImpl;
import cn.iocoder.yudao.module.mes.service.pro.task.MesProTaskServiceImpl;
import cn.iocoder.yudao.module.mes.service.pro.workorder.MesProWorkOrderService;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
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

import java.math.BigDecimal;
import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomLongId;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomPojo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Pro task / task issue / route process audit behaviour test: reads the actual rows in
 * {@code system_operate_log}, proving the {@code @LogRecord} annotations really persist.
 *
 * 生产任务、生产任务投料与工艺路线工业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明这些 {@code @LogRecord} 注解真的落库。
 */
@Import({MesProTaskServiceImpl.class, MesProTaskIssueServiceImpl.class, MesProRouteProcessServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class MesProTaskAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private MesProTaskServiceImpl taskService;

    @Resource
    private MesProTaskIssueServiceImpl taskIssueService;

    @Resource
    private MesProRouteProcessServiceImpl routeProcessService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @Resource
    private MesProTaskMapper taskMapper;

    @MockitoBean
    private MesProWorkOrderService workOrderService;
    @MockitoBean
    private MesMdWorkstationService workstationService;
    @MockitoBean
    private MesProRouteService routeService;
    @MockitoBean
    private MesProProcessService processService;
    @MockitoBean
    private MesMdItemService itemService;
    @MockitoBean
    private MesMdAutoCodeRecordService autoCodeRecordService;
    @MockitoBean
    private MesMdUnitMeasureService unitMeasureService;
    @MockitoBean
    private MesProRouteProductService routeProductService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateTask_writesOneAuditRow() {
        login();
        Long workOrderId = randomLongId();
        Long workstationId = randomLongId();
        Long routeId = randomLongId();
        Long processId = randomLongId();
        Long itemId = randomLongId();
        when(workOrderService.validateWorkOrderExists(workOrderId)).thenReturn(randomPojo(MesProWorkOrderDO.class));
        MesMdItemDO item = randomPojo(MesMdItemDO.class, o -> o.setUnitMeasureId(null));
        when(itemService.validateItemExists(itemId)).thenReturn(item);
        when(autoCodeRecordService.generateAutoCode(anyString())).thenReturn("T-" + System.nanoTime());

        MesProTaskSaveReqVO reqVO = new MesProTaskSaveReqVO();
        reqVO.setWorkOrderId(workOrderId);
        reqVO.setWorkstationId(workstationId);
        reqVO.setRouteId(routeId);
        reqVO.setProcessId(processId);
        reqVO.setItemId(itemId);
        reqVO.setQuantity(BigDecimal.TEN);
        Long taskId = taskService.createTask(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 生产任务", row.getType());
        assertEquals("创建生产任务", row.getSubType());
        assertEquals(taskId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(taskId)));
    }

    @Test
    public void testCreateTaskIssue_writesOneAuditRow() {
        login();
        MesProTaskDO task = randomPojo(MesProTaskDO.class);
        taskMapper.insert(task);
        Long taskId = task.getId();

        MesProTaskIssueSaveReqVO reqVO = new MesProTaskIssueSaveReqVO();
        reqVO.setTaskId(taskId);
        reqVO.setItemId(randomLongId());
        reqVO.setIssuedQuantity(BigDecimal.ONE);
        Long issueId = taskIssueService.createTaskIssue(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 生产任务投料", row.getType());
        assertEquals("创建生产任务投料", row.getSubType());
        assertEquals(issueId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    @Test
    public void testCreateRouteProcess_writesOneAuditRow() {
        login();
        Long routeId = randomLongId();
        Long processId = randomLongId();
        when(routeService.getRoute(routeId)).thenReturn(randomPojo(MesProRouteDO.class));
        when(processService.getProcess(processId)).thenReturn(randomPojo(MesProProcessDO.class));

        MesProRouteProcessSaveReqVO reqVO = new MesProRouteProcessSaveReqVO();
        reqVO.setRouteId(routeId);
        reqVO.setProcessId(processId);
        reqVO.setSort(1);
        reqVO.setKeyFlag(false);
        Long routeProcessId = routeProcessService.createRouteProcess(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 工艺路线工序", row.getType());
        assertEquals("创建工艺路线工序", row.getSubType());
        assertEquals(routeProcessId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
