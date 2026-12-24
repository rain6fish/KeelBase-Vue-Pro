package cn.iocoder.yudao.module.oa.service.travel;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.bpm.api.task.BpmProcessInstanceApi;
import cn.iocoder.yudao.module.bpm.enums.task.BpmProcessInstanceStatusEnum;
import cn.iocoder.yudao.module.oa.dal.dataobject.travel.OaTravelApplyDO;
import cn.iocoder.yudao.module.oa.dal.mysql.travel.OaTravelApplyMapper;
import cn.iocoder.yudao.module.oa.dal.redis.no.OaNoRedisDAO;
import cn.iocoder.yudao.module.oa.service.attendance.OaAttendanceService;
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

/**
 * OA travel-apply cancel audit behaviour test: reads the actual row in {@code system_operate_log},
 * proving {@code @LogRecord} persists instead of only annotating.
 *
 * OA 出差申请撤回端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，而不是只断言注解文本。
 */
@Import({OaTravelApplyServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaTravelApplyAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final Long APPLICANT_USER_ID = 10L;
    private static final String SECRET_REASON = "SECRET-TRAVEL-REASON";

    @Resource
    private OaTravelApplyService travelApplyService;

    @Resource
    private OaTravelApplyMapper travelApplyMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private OaAttendanceService attendanceService;
    @MockitoBean
    private OaNoRedisDAO noRedisDAO;
    @MockitoBean
    private AdminUserApi adminUserApi;
    @MockitoBean
    private BpmProcessInstanceApi processInstanceApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCancelTravelApply_writesOneAuditRowWithoutReason() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
        // 准备审批中的本人单据：事由是长文本，不得进 action
        OaTravelApplyDO travelApply = new OaTravelApplyDO().setNo("TRAVEL-20261224-001").setDeptId(1L)
                .setReason(SECRET_REASON).setStatus(BpmProcessInstanceStatusEnum.RUNNING.getStatus())
                .setProcessInstanceId("process-1");
        travelApply.setCreator(APPLICANT_USER_ID.toString());
        travelApplyMapper.insert(travelApply);

        // 撤回出差申请
        travelApplyService.cancelTravelApply(travelApply.getId(), APPLICANT_USER_ID);

        // 断言 system_operate_log 真的落了一行
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("OA 出差申请", row.getType());
        assertEquals("撤回出差申请", row.getSubType());
        assertEquals(travelApply.getId(), row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertTrue(row.getAction().contains(travelApply.getId().toString()));
        // 出差事由一律不进 action
        assertFalse(row.getAction().contains(SECRET_REASON));
    }

}
