package cn.iocoder.yudao.module.oa.service.attendance;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.oa.controller.admin.attendance.vo.OaAttendanceUpdateReqVO;
import cn.iocoder.yudao.module.oa.dal.dataobject.attendance.OaAttendanceDO;
import cn.iocoder.yudao.module.oa.dal.mysql.attendance.OaAttendanceMapper;
import cn.iocoder.yudao.module.oa.enums.attendance.OaAttendanceStatusEnum;
import cn.iocoder.yudao.module.oa.enums.attendance.OaAttendanceTypeEnum;
import cn.iocoder.yudao.module.oa.framework.config.OaProperties;
import cn.iocoder.yudao.module.oa.service.leave.OaLeaveApplyService;
import cn.iocoder.yudao.module.oa.service.travel.OaTravelApplyService;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomPojo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for the two attendance-management endpoints: asserts real rows in system_operate_log.
 * 考勤管理两个写接口（修改/删除）的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({OaAttendanceServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaAttendanceAuditTest extends BaseDbUnitTest {

    @Resource
    private OaAttendanceService attendanceService;

    @Resource
    private OaAttendanceMapper attendanceMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private OaProperties properties;
    @MockitoBean
    private OaLeaveApplyService leaveApplyService;
    @MockitoBean
    private OaTravelApplyService travelApplyService;
    @MockitoBean
    private AdminUserApi adminUserApi;

    @BeforeEach
    public void before() {
        mockLoginUser();
        when(adminUserApi.getUserListBySubordinate(1024L))
                .thenReturn(List.of(new AdminUserRespDTO().setId(2048L)));
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateAttendance_writesOneAuditRow() {
        OaAttendanceDO attendance = insertAttendance();
        OaAttendanceUpdateReqVO reqVO = new OaAttendanceUpdateReqVO().setId(attendance.getId())
                .setStatus(OaAttendanceStatusEnum.LATE.getStatus()).setRemark("补录迟到");

        attendanceService.updateAttendance(reqVO, 1024L);

        OperateLogDO row = singleRow();
        assertEquals(attendance.getId(), row.getBizId());
        assertEquals("OA 考勤", row.getType());
        assertEquals("修改考勤记录", row.getSubType());
        assertTrue(row.getAction().contains(String.valueOf(OaAttendanceStatusEnum.LATE.getStatus())),
                "action 应写明新状态: " + row.getAction());
    }

    @Test
    public void testDeleteAttendance_writesOneAuditRow() {
        OaAttendanceDO attendance = insertAttendance();

        attendanceService.deleteAttendance(attendance.getId(), 1024L);

        OperateLogDO row = singleRow();
        assertEquals(attendance.getId(), row.getBizId());
        assertEquals("OA 考勤", row.getType());
        assertEquals("删除考勤记录", row.getSubType());
    }

    @Test
    public void testClockAttendance_writesRowKeyedByRecordId() {
        // 放开打卡时间窗，让当前时刻可以打卡
        OaProperties.Attendance attendanceConfig = new OaProperties.Attendance()
                .setClockBeginTime(LocalTime.MIN).setWorkEndTime(LocalTime.MAX);
        when(properties.getAttendance()).thenReturn(attendanceConfig);

        Long attendanceId = attendanceService.clockAttendance(1024L, "127.0.0.1");

        OperateLogDO row = singleRow();
        assertEquals(attendanceId, row.getBizId(), "biz_id 应为考勤记录 id，不是操作人 id");
        assertEquals("OA 考勤", row.getType());
        assertEquals("考勤打卡", row.getSubType());
        assertNotNull(attendanceMapper.selectById(attendanceId));
    }

    private OaAttendanceDO insertAttendance() {
        OaAttendanceDO attendance = randomPojo(OaAttendanceDO.class, o -> o.setId(null).setUserId(2048L)
                .setType(OaAttendanceTypeEnum.CLOCK_IN.getType())
                .setStatus(OaAttendanceStatusEnum.NORMAL.getStatus())
                .setAttendanceTime(LocalDateTime.now().withNano(0)));
        attendanceMapper.insert(attendance);
        return attendance;
    }

    private OperateLogDO singleRow() {
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        assertEquals(Long.valueOf(1024L), rows.get(0).getUserId());
        return rows.get(0);
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
