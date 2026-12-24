package cn.iocoder.yudao.module.oa.service.meetingroom;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.bpm.api.task.BpmProcessInstanceApi;
import cn.iocoder.yudao.module.bpm.enums.task.BpmProcessInstanceStatusEnum;
import cn.iocoder.yudao.module.oa.dal.dataobject.meetingroom.OaMeetingRoomBookingDO;
import cn.iocoder.yudao.module.oa.dal.dataobject.meetingroom.OaMeetingRoomDO;
import cn.iocoder.yudao.module.oa.dal.mysql.meetingroom.OaMeetingRoomBookingMapper;
import cn.iocoder.yudao.module.oa.dal.redis.no.OaNoRedisDAO;
import cn.iocoder.yudao.module.oa.enums.meetingroom.OaMeetingRoomBookingScopeEnum;
import cn.iocoder.yudao.module.oa.enums.meetingroom.OaMeetingRoomReminderTypeEnum;
import cn.iocoder.yudao.module.oa.enums.meetingroom.OaMeetingRoomStatusEnum;
import cn.iocoder.yudao.module.oa.enums.meetingroom.OaMeetingRoomUseStatusEnum;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * OA meeting-room booking submit and cancel audit behaviour test: reads the actual rows in
 * {@code system_operate_log}, proving {@code @LogRecord} persists instead of only annotating.
 *
 * OA 会议室预定提交与取消端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，而不是只断言注解文本。
 */
@Import({OaMeetingRoomBookingServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaMeetingRoomBookingAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final Long APPLICANT_USER_ID = 10L;
    private static final Long ROOM_ID = 5L;
    private static final String SECRET_TITLE = "SECRET-BOOKING-TITLE";

    @Resource
    private OaMeetingRoomBookingService bookingService;

    @Resource
    private OaMeetingRoomBookingMapper bookingMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private OaMeetingRoomService meetingRoomService;
    @MockitoBean
    private AdminUserApi adminUserApi;
    @MockitoBean
    private OaNoRedisDAO noRedisDAO;
    @MockitoBean
    private BpmProcessInstanceApi processInstanceApi;
    @MockitoBean
    private NotifyMessageSendApi notifyMessageSendApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testSubmitAndCancelBooking_writeTwoAuditRowsWithoutTitle() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
        // 准备会议室与预定草稿：会议主题属于会议内容，不得进 action
        when(meetingRoomService.validateMeetingRoomExists(ROOM_ID)).thenReturn(new OaMeetingRoomDO()
                .setId(ROOM_ID).setName("101 项目讨论室").setAllowBooking(true)
                .setStatus(OaMeetingRoomStatusEnum.NORMAL.getStatus()).setNeedApproval(true)
                .setBookingScope(OaMeetingRoomBookingScopeEnum.ALL.getScope()));
        when(processInstanceApi.createProcessInstance(anyLong(), any())).thenReturn("process-1");
        OaMeetingRoomBookingDO booking = new OaMeetingRoomBookingDO().setNo("BOOKING-20261224-001")
                .setRoomId(ROOM_ID).setTitle(SECRET_TITLE)
                .setStartTime(LocalDateTime.now().plusHours(1)).setEndTime(LocalDateTime.now().plusHours(2))
                .setModeratorUserId(APPLICANT_USER_ID).setReminded(false)
                .setReminderType(OaMeetingRoomReminderTypeEnum.NONE.getType())
                .setStatus(BpmProcessInstanceStatusEnum.NOT_START.getStatus())
                .setUseStatus(OaMeetingRoomUseStatusEnum.PENDING.getStatus());
        booking.setCreator(APPLICANT_USER_ID.toString());
        bookingMapper.insert(booking);

        // 提交预定，再模拟审批通过后取消待使用的预约
        bookingService.submitMeetingRoomBooking(booking.getId(), APPLICANT_USER_ID);
        bookingMapper.updateById(new OaMeetingRoomBookingDO().setId(booking.getId())
                .setStatus(BpmProcessInstanceStatusEnum.APPROVE.getStatus())
                .setUseStatus(OaMeetingRoomUseStatusEnum.PENDING.getStatus()));
        bookingService.cancelMeetingRoomBooking(booking.getId(), APPLICANT_USER_ID);

        // 断言 system_operate_log 真的落了两行
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(2, rows.size());
        rows.forEach(row -> {
            assertEquals("OA 会议室预定", row.getType());
            assertEquals(booking.getId(), row.getBizId());
            assertEquals(LOGIN_USER_ID, row.getUserId());
            assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
            // 会议主题一律不进 action
            assertFalse(row.getAction().contains(SECRET_TITLE));
        });
        OperateLogDO submitRow = rows.stream()
                .filter(row -> "提交会议室预定".equals(row.getSubType())).findFirst().orElseThrow();
        assertTrue(submitRow.getAction().contains("审批=true"));
        OperateLogDO cancelRow = rows.stream()
                .filter(row -> "取消会议室预定".equals(row.getSubType())).findFirst().orElseThrow();
        assertTrue(cancelRow.getAction().contains("取消待使用的预约"));
    }

}
