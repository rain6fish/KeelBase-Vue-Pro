package cn.iocoder.yudao.module.oa.service.leave;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.bpm.api.task.BpmProcessInstanceApi;
import cn.iocoder.yudao.module.bpm.enums.task.BpmProcessInstanceStatusEnum;
import cn.iocoder.yudao.module.oa.controller.admin.leave.vo.OaLeaveApplySubmitReqVO;
import cn.iocoder.yudao.module.oa.dal.dataobject.leave.OaLeaveApplyDO;
import cn.iocoder.yudao.module.oa.dal.mysql.leave.OaLeaveApplyMapper;
import cn.iocoder.yudao.module.oa.service.attendance.OaAttendanceService;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * OA leave-apply submit audit behaviour test: reads the actual row in {@code system_operate_log},
 * proving {@code @LogRecord} persists instead of only annotating.
 *
 * OA 请假申请提交端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，而不是只断言注解文本。
 */
@Import({OaLeaveApplyServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaLeaveApplyAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final Long APPLICANT_USER_ID = 10L;
    private static final String SECRET_REASON = "SECRET-LEAVE-REASON";

    @Resource
    private OaLeaveApplyService leaveApplyService;

    @Resource
    private OaLeaveApplyMapper leaveApplyMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private OaAttendanceService attendanceService;
    @MockitoBean
    private BpmProcessInstanceApi processInstanceApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testSubmitLeaveApply_writesOneAuditRowWithoutReason() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
        // 准备本人草稿：事由是长文本，不得进 action
        OaLeaveApplyDO leaveApply = new OaLeaveApplyDO().setType(1).setDays(2).setReason(SECRET_REASON)
                .setStatus(BpmProcessInstanceStatusEnum.NOT_START.getStatus());
        leaveApply.setCreator(APPLICANT_USER_ID.toString());
        leaveApplyMapper.insert(leaveApply);
        when(processInstanceApi.createProcessInstance(anyLong(), any())).thenReturn("process-1");

        // 提交请假申请
        leaveApplyService.submitLeaveApply(new OaLeaveApplySubmitReqVO().setId(leaveApply.getId()), APPLICANT_USER_ID);

        // 断言 system_operate_log 真的落了一行
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("OA 请假申请", row.getType());
        assertEquals("提交请假申请", row.getSubType());
        assertEquals(leaveApply.getId(), row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertTrue(row.getAction().contains(leaveApply.getId().toString()));
        // 请假事由一律不进 action
        assertFalse(row.getAction().contains(SECRET_REASON));
    }

}
