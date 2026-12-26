package cn.iocoder.yudao.module.im.service;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.im.dal.dataobject.rtc.ImRtcCallDO;
import cn.iocoder.yudao.module.im.dal.mysql.rtc.ImRtcCallMapper;
import cn.iocoder.yudao.module.im.enums.ImConversationTypeEnum;
import cn.iocoder.yudao.module.im.enums.rtc.ImRtcCallStatusEnum;
import cn.iocoder.yudao.module.im.framework.config.ImProperties;
import cn.iocoder.yudao.module.im.framework.rtc.core.LiveKitClient;
import cn.iocoder.yudao.module.im.service.friend.ImFriendService;
import cn.iocoder.yudao.module.im.service.group.ImGroupMemberService;
import cn.iocoder.yudao.module.im.service.message.ImGroupMessageService;
import cn.iocoder.yudao.module.im.service.message.ImPrivateMessageService;
import cn.iocoder.yudao.module.im.service.rtc.ImRtcCallServiceImpl;
import cn.iocoder.yudao.module.im.dal.redis.rtc.ImRtcCallLockRedisDAO;
import cn.iocoder.yudao.module.im.service.websocket.ImWebSocketService;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * IM RTC audit behaviour test: proves the room-keyed RTC rows use a numeric biz id.
 * The room is an alphanumeric UUID in production; a bizNo bound to the room would fail
 * {@code Long.parseLong} and the row would be dropped silently.
 *
 * IM 实时通话业务审计行为测试：证明按 room 定位的 RTC 行用的是数字业务编号。
 * 线上 room 是字母数字混排的 UUID；bizNo 若绑定 room，会在 {@code Long.parseLong} 处解析失败、
 * 整行被静默丢弃。
 */
@Import({ImRtcCallServiceImpl.class, ImProperties.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class ImRtcAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final String ROOM = "f47ac10b58cc4372a567";

    @Resource
    private ImRtcCallServiceImpl rtcCallService;

    @Resource
    private ImRtcCallMapper rtcCallMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private ImGroupMemberService groupMemberService;
    @MockitoBean
    private ImFriendService friendService;
    @MockitoBean
    private ImWebSocketService webSocketService;
    @MockitoBean
    private ImPrivateMessageService privateMessageService;
    @MockitoBean
    private ImGroupMessageService groupMessageService;
    @MockitoBean
    private ImRtcCallLockRedisDAO rtcCallLockRedisDAO;
    @MockitoBean
    private LiveKitClient liveKitClient;
    @MockitoBean
    private AdminUserApi adminUserApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testJoinCall_writesOneAuditRowWithNumericCallId() {
        login();
        ImRtcCallDO call = new ImRtcCallDO().setRoom(ROOM)
                .setConversationType(ImConversationTypeEnum.GROUP.getType()).setMediaType(1)
                .setInviterUserId(2048L).setGroupId(99L).setStatus(ImRtcCallStatusEnum.CREATED.getStatus())
                .setStartTime(LocalDateTime.now());
        rtcCallMapper.insert(call);

        rtcCallService.joinCall(LOGIN_USER_ID, ROOM);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("IM 音视频通话", row.getType());
        assertEquals("加入通话", row.getSubType());
        assertEquals(call.getId(), row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
