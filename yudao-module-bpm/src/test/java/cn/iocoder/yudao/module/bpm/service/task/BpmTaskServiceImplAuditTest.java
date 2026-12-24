package cn.iocoder.yudao.module.bpm.service.task;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.bpm.controller.admin.task.vo.task.BpmTaskApproveReqVO;
import cn.iocoder.yudao.module.bpm.service.comment.BpmCommentService;
import cn.iocoder.yudao.module.bpm.service.definition.BpmFormService;
import cn.iocoder.yudao.module.bpm.service.definition.BpmModelService;
import cn.iocoder.yudao.module.bpm.service.definition.BpmProcessDefinitionService;
import cn.iocoder.yudao.module.bpm.service.message.BpmMessageService;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import com.mzt.logapi.starter.annotation.LogRecord;
import jakarta.annotation.Resource;
import org.flowable.bpmn.model.BpmnModel;
import org.flowable.bpmn.model.Process;
import org.flowable.bpmn.model.UserTask;
import org.flowable.engine.HistoryService;
import org.flowable.engine.ManagementService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.flowable.task.api.TaskQuery;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;

import static cn.iocoder.yudao.module.bpm.enums.LogRecordConstants.BPM_TASK_TYPE;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for the admin approve endpoint: reads the actual {@code system_operate_log}
 * rows and proves the reason text never reaches the audit row.
 *
 * 管理后台通过任务的审计行为测试：读取 {@code system_operate_log} 的实际行，并证明意见原文不会进入审计行。
 */
@Import({BpmTaskServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class BpmTaskServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private BpmTaskService taskService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private TaskService flowableTaskService;
    @MockitoBean
    private HistoryService historyService;
    @MockitoBean
    private RuntimeService runtimeService;
    @MockitoBean
    private ManagementService managementService;
    @MockitoBean
    private BpmProcessInstanceService processInstanceService;
    @MockitoBean
    private BpmProcessDefinitionService bpmProcessDefinitionService;
    @MockitoBean
    private BpmProcessInstanceCopyService processInstanceCopyService;
    @MockitoBean
    private BpmCommentService commentService;
    @MockitoBean
    private BpmModelService modelService;
    @MockitoBean
    private BpmMessageService messageService;
    @MockitoBean
    private BpmFormService formService;
    @MockitoBean
    private AdminUserApi adminUserApi;
    @MockitoBean
    private DeptApi deptApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testApproveTaskByAdmin_writesAuditRowWithoutReasonText() {
        mockLoginUser();
        mockApproveTaskDependencies();

        String reason = "这是审批意见正文，不能写进审计行";
        BpmTaskApproveReqVO reqVO = new BpmTaskApproveReqVO()
                .setId("9001").setReason(reason);
        taskService.approveTaskByAdmin(1024L, reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(Long.valueOf(9001L), row.getBizId());
        assertEquals("BPM 任务", row.getType());
        assertEquals("通过任务", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertTrue(row.getAction().contains("9001"), "action 应含任务编号: " + row.getAction());
        assertTrue(row.getAction().contains(String.valueOf(reason.length())),
                "action 应含意见长度: " + row.getAction());
        assertFalse(row.getAction().contains(reason), "action 不得含意见原文: " + row.getAction());
    }

    @Test
    public void testTaskAuditRows_areKeyedByTaskIdNotOperator() {
        for (Method method : BpmTaskServiceImpl.class.getDeclaredMethods()) {
            LogRecord logRecord = method.getAnnotation(LogRecord.class);
            if (logRecord == null || !BPM_TASK_TYPE.equals(logRecord.type())) {
                continue;
            }
            assertFalse(logRecord.bizNo().contains("#userId"),
                    method.getName() + " 的 bizNo 不得记操作人: " + logRecord.bizNo());
        }
    }

    private void mockApproveTaskDependencies() {
        Task task = mock(Task.class);
        when(task.getId()).thenReturn("9001");
        when(task.getAssignee()).thenReturn("1024");
        when(task.getProcessInstanceId()).thenReturn("pi-1");
        when(task.getProcessDefinitionId()).thenReturn("def-1");
        when(task.getTaskDefinitionKey()).thenReturn("task_key");
        TaskQuery taskQuery = mock(TaskQuery.class);
        when(flowableTaskService.createTaskQuery()).thenReturn(taskQuery);
        when(taskQuery.taskId(anyString())).thenReturn(taskQuery);
        when(taskQuery.includeTaskLocalVariables()).thenReturn(taskQuery);
        when(taskQuery.singleResult()).thenReturn(task);

        ProcessInstance instance = mock(ProcessInstance.class);
        when(instance.getProcessVariables()).thenReturn(new HashMap<>());
        when(processInstanceService.getProcessInstance("pi-1")).thenReturn(instance);

        Process process = new Process();
        process.setId("process-1");
        UserTask userTask = new UserTask();
        userTask.setId("task_key");
        process.addFlowElement(userTask);
        BpmnModel bpmnModel = new BpmnModel();
        bpmnModel.addProcess(process);
        when(modelService.getBpmnModelByDefinitionId("def-1")).thenReturn(bpmnModel);
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
