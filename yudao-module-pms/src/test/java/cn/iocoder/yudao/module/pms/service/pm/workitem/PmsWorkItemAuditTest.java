package cn.iocoder.yudao.module.pms.service.pm.workitem;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.pms.controller.admin.pm.workitem.vo.status.PmsWorkItemStatusUpdateReqVO;
import cn.iocoder.yudao.module.pms.dal.dataobject.pm.project.PmsProjectDO;
import cn.iocoder.yudao.module.pms.dal.dataobject.pm.workitem.PmsWorkItemDO;
import cn.iocoder.yudao.module.pms.dal.dataobject.pm.workitem.PmsWorkItemStatusDO;
import cn.iocoder.yudao.module.pms.dal.mysql.pm.workitem.PmsWorkItemMapper;
import cn.iocoder.yudao.module.pms.enums.pm.project.PmsProjectStatusEnum;
import cn.iocoder.yudao.module.pms.enums.pm.workitem.PmsWorkItemLifecycleStatusEnum;
import cn.iocoder.yudao.module.pms.enums.pm.workitem.PmsWorkItemStatusTypeEnum;
import cn.iocoder.yudao.module.pms.enums.pm.workitem.PmsWorkItemTypeEnum;
import cn.iocoder.yudao.module.pms.service.pm.iteration.PmsIterationService;
import cn.iocoder.yudao.module.pms.service.pm.project.PmsProjectMemberService;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.api.notify.NotifyMessageSendApi;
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
 * PMS work item status update audit behaviour test: reads the actual row in {@code system_operate_log},
 * proving {@code @LogRecord} persists the operator and the status transition instead of the description body.
 *
 * PMS 工作项状态变更端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，action 记操作人与状态流转、不记任务描述。
 */
@Import({PmsWorkItemServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class PmsWorkItemAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final Long PROJECT_ID = 200L;
    private static final Long OLD_STATUS_ID = 301L;
    private static final Long NEW_STATUS_ID = 302L;
    private static final String SECRET_DESCRIPTION = "SECRET-WORK-ITEM-DESCRIPTION-BODY";

    @Resource
    private PmsWorkItemService workItemService;

    @Resource
    private PmsWorkItemMapper workItemMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private PmsWorkItemCommentService workItemCommentService;
    @MockitoBean
    private PmsWorkItemWorkLogService workItemWorkLogService;
    @MockitoBean
    private PmsWorkItemUserSortService workItemUserSortService;
    @MockitoBean
    private PmsProjectMemberService projectMemberService;
    @MockitoBean
    private PmsIterationService iterationService;
    @MockitoBean
    private PmsWorkItemStatusService workItemStatusService;
    @MockitoBean
    private PmsWorkItemLabelService workItemLabelService;
    @MockitoBean
    private PmsWorkItemActivityService workItemActivityService;
    @MockitoBean
    private NotifyMessageSendApi notifyMessageSendApi;
    @MockitoBean
    private AdminUserApi adminUserApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateWorkItemStatus_writesOneAuditRowWithTransition() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
        // 准备工作项：处于正常状态、旧状态为「未开始」，描述里有哨兵串
        PmsWorkItemDO workItem = new PmsWorkItemDO().setProjectId(PROJECT_ID)
                .setType(PmsWorkItemTypeEnum.TASK.getType()).setSerialNumber(1).setName("审计任务")
                .setDescription(SECRET_DESCRIPTION).setPriority(0).setStatusId(OLD_STATUS_ID)
                .setStatus(PmsWorkItemStatusTypeEnum.PENDING.getType())
                .setLifecycleStatus(PmsWorkItemLifecycleStatusEnum.ACTIVE.getStatus()).setSort(1);
        workItemMapper.insert(workItem);
        // 准备项目与状态校验结果
        when(projectMemberService.validateProjectWritable(PROJECT_ID, LOGIN_USER_ID))
                .thenReturn(new PmsProjectDO().setId(PROJECT_ID).setName("审计项目")
                        .setStatus(PmsProjectStatusEnum.ACTIVE.getStatus()));
        when(workItemStatusService.validateWorkItemStatus(NEW_STATUS_ID, PROJECT_ID, workItem.getType()))
                .thenReturn(new PmsWorkItemStatusDO().setId(NEW_STATUS_ID).setProjectId(PROJECT_ID)
                        .setWorkItemType(workItem.getType()).setName("进行中")
                        .setStatusType(PmsWorkItemStatusTypeEnum.PROCESSING.getType()));
        when(workItemStatusService.getWorkItemStatus(OLD_STATUS_ID))
                .thenReturn(new PmsWorkItemStatusDO().setId(OLD_STATUS_ID).setName("未开始"));

        // 调用状态变更
        workItemService.updateWorkItemStatus(new PmsWorkItemStatusUpdateReqVO()
                .setId(workItem.getId()).setStatusId(NEW_STATUS_ID), LOGIN_USER_ID);

        // 断言 system_operate_log 真的落了一行，biz_id 指向该工作项
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("PMS 工作项", row.getType());
        assertEquals("更新工作项状态", row.getSubType());
        assertEquals(workItem.getId(), row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains("未开始"));
        assertTrue(row.getAction().contains("进行中"));
        assertFalse(row.getAction().contains(SECRET_DESCRIPTION));
    }

}
