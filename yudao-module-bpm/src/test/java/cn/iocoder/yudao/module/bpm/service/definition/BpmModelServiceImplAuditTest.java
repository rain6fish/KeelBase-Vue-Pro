package cn.iocoder.yudao.module.bpm.service.definition;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.bpm.framework.flowable.core.candidate.BpmTaskCandidateInvoker;
import cn.iocoder.yudao.module.bpm.service.task.BpmProcessInstanceCopyService;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.history.HistoricProcessInstanceQuery;
import org.flowable.engine.repository.Model;
import org.flowable.engine.repository.ModelQuery;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.engine.runtime.ProcessInstanceQuery;
import org.flowable.task.api.Task;
import org.flowable.task.api.TaskQuery;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for the model clean endpoint: reads the actual {@code system_operate_log}
 * row and proves the cascade size is recorded.
 *
 * 清理流程模型端点的审计行为测试：读取 {@code system_operate_log} 的实际行，并证明级联规模被记下。
 */
@Import({BpmModelServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class BpmModelServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private BpmModelServiceImpl modelService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private RepositoryService repositoryService;
    @MockitoBean
    private BpmProcessDefinitionService processDefinitionService;
    @MockitoBean
    private BpmFormService bpmFormService;
    @MockitoBean
    private BpmTaskCandidateInvoker taskCandidateInvoker;
    @MockitoBean
    private HistoryService historyService;
    @MockitoBean
    private RuntimeService runtimeService;
    @MockitoBean
    private TaskService taskService;
    @MockitoBean
    private BpmProcessInstanceCopyService processInstanceCopyService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCleanModel_writesAuditRowWithCascadeSize() {
        mockLoginUser();
        String modelId = "model-1";
        mockModel(modelId);

        ProcessInstance processInstance = mock(ProcessInstance.class);
        when(processInstance.getId()).thenReturn("pi-1");
        ProcessInstanceQuery processInstanceQuery = mock(ProcessInstanceQuery.class);
        when(runtimeService.createProcessInstanceQuery()).thenReturn(processInstanceQuery);
        when(processInstanceQuery.processDefinitionKey("leave")).thenReturn(processInstanceQuery);
        when(processInstanceQuery.list()).thenReturn(List.of(processInstance));

        HistoricProcessInstance historicProcessInstance = mock(HistoricProcessInstance.class);
        when(historicProcessInstance.getId()).thenReturn("hpi-1");
        HistoricProcessInstanceQuery historicQuery = mock(HistoricProcessInstanceQuery.class);
        when(historyService.createHistoricProcessInstanceQuery()).thenReturn(historicQuery);
        when(historicQuery.processDefinitionKey("leave")).thenReturn(historicQuery);
        when(historicQuery.list()).thenReturn(List.of(historicProcessInstance));

        Task task = mock(Task.class);
        when(task.getId()).thenReturn("task-1");
        TaskQuery taskQuery = mock(TaskQuery.class);
        when(taskService.createTaskQuery()).thenReturn(taskQuery);
        when(taskQuery.processDefinitionKey("leave")).thenReturn(taskQuery);
        when(taskQuery.list()).thenReturn(List.of(task));

        modelService.cleanModel(1024L, modelId);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(Long.valueOf(1024L), row.getBizId());
        assertEquals("BPM 流程模型", row.getType());
        assertEquals("清理流程模型", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertTrue(row.getAction().contains("leave"), "action 应写明模型标识: " + row.getAction());
        assertTrue(row.getAction().contains("1 个在跑实例"), "action 应写明在跑实例数: " + row.getAction());
        assertTrue(row.getAction().contains("1 条历史实例"), "action 应写明历史实例数: " + row.getAction());
        assertTrue(row.getAction().contains("1 条任务"), "action 应写明任务数: " + row.getAction());
    }

    private void mockModel(String modelId) {
        Model model = mock(Model.class);
        when(model.getId()).thenReturn(modelId);
        when(model.getKey()).thenReturn("leave");
        when(model.getName()).thenReturn("请假流程");
        when(model.getMetaInfo()).thenReturn("{\"managerUserIds\":[1024]}");
        when(model.getCreateTime()).thenReturn(new Date(0L));
        when(model.getLastUpdateTime()).thenReturn(new Date(0L));
        ModelQuery modelQuery = mock(ModelQuery.class);
        when(repositoryService.createModelQuery()).thenReturn(modelQuery);
        when(modelQuery.modelId(modelId)).thenReturn(modelQuery);
        when(modelQuery.modelTenantId(any())).thenReturn(modelQuery);
        when(modelQuery.singleResult()).thenReturn(model);
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
