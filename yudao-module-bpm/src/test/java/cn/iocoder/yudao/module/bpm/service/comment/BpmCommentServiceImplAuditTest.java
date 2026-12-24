package cn.iocoder.yudao.module.bpm.service.comment;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.bpm.controller.admin.comment.vo.BpmCommentCreateReqVO;
import cn.iocoder.yudao.module.bpm.service.task.BpmTaskService;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * bpm 流程评论创建的业务审计行为测试：断言 {@code system_operate_log} 真落行，且 action 不含评论正文。
 *
 * Audit behaviour test for the bpm comment create: asserts a real row in system_operate_log and that
 * the action never carries the comment body.
 */
@Import({BpmCommentServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class BpmCommentServiceImplAuditTest extends BaseDbUnitTest {

    private static final String COMMENT_BODY = "SENTINEL-COMMENT-BODY";

    @Resource
    private BpmCommentServiceImpl commentService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private BpmTaskService bpmTaskService;
    @MockitoBean
    private TaskService taskService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateComment_writesOneRowAnchoredOnOperator() {
        mockLoginUser();
        Task task = mock(Task.class);
        when(task.getId()).thenReturn("task-uuid-1");
        when(task.getProcessInstanceId()).thenReturn("proc-uuid-1");
        when(bpmTaskService.validateTaskExists("task-uuid-1")).thenReturn(task);

        BpmCommentCreateReqVO reqVO = new BpmCommentCreateReqVO();
        reqVO.setTaskId("task-uuid-1");
        reqVO.setMessage(COMMENT_BODY);
        commentService.createComment(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        assertEquals("添加流程评论", rows.get(0).getSubType());
        assertEquals(1024L, rows.get(0).getBizId(), "模型/任务的 Flowable 编号是 UUID，biz_id 取操作人");
        assertTrue(rows.get(0).getAction().contains("task-uuid-1"));
        assertTrue(rows.get(0).getAction().contains(String.valueOf(COMMENT_BODY.length())));
        assertFalse(rows.get(0).getAction().contains(COMMENT_BODY), "action 不得含评论正文");
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
