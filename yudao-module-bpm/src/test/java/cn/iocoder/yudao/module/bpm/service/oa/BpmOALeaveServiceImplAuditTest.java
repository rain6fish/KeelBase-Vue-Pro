package cn.iocoder.yudao.module.bpm.service.oa;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.bpm.api.task.BpmProcessInstanceApi;
import cn.iocoder.yudao.module.bpm.controller.admin.oa.vo.BpmOALeaveCreateReqVO;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * bpm OA 请假发起的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 *
 * Audit behaviour test for the bpm OA leave create: asserts a real row in system_operate_log.
 */
@Import({BpmOALeaveServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class BpmOALeaveServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private BpmOALeaveServiceImpl leaveService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private BpmProcessInstanceApi processInstanceApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateLeave_writesOneRowAnchoredOnLeaveId() {
        mockLoginUser();
        when(processInstanceApi.createProcessInstance(anyLong(), any())).thenReturn("proc-uuid-1");

        BpmOALeaveCreateReqVO reqVO = new BpmOALeaveCreateReqVO();
        reqVO.setStartTime(LocalDateTime.now());
        reqVO.setEndTime(LocalDateTime.now().plusDays(2));
        reqVO.setType(1);
        reqVO.setReason("trip");
        Long leaveId = leaveService.createLeave(1L, reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        assertEquals("发起请假申请", rows.get(0).getSubType());
        assertEquals(leaveId, rows.get(0).getBizId());
        assertTrue(rows.get(0).getAction().contains("1"), "action 应含请假类型: " + rows.get(0).getAction());
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
