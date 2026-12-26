package cn.iocoder.yudao.module.im.service;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.im.dal.dataobject.friend.ImFriendDO;
import cn.iocoder.yudao.module.im.dal.dataobject.message.ImChannelMessageDO;
import cn.iocoder.yudao.module.im.dal.mysql.friend.ImFriendMapper;
import cn.iocoder.yudao.module.im.dal.mysql.message.ImChannelMessageMapper;
import cn.iocoder.yudao.module.im.service.channel.ImChannelMaterialService;
import cn.iocoder.yudao.module.im.service.conversation.ImConversationReadService;
import cn.iocoder.yudao.module.im.service.friend.ImFriendServiceImpl;
import cn.iocoder.yudao.module.im.service.message.ImChannelMessageServiceImpl;
import cn.iocoder.yudao.module.im.service.message.ImPrivateMessageService;
import cn.iocoder.yudao.module.im.service.websocket.ImWebSocketService;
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

import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomPojo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * IM self-service audit behaviour test: reads the actual rows in {@code system_operate_log},
 * proving the {@code @LogRecord} annotations on user-side friend and message actions really persist.
 *
 * IM 用户自助动作业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明拉黑好友与频道已读上的 {@code @LogRecord} 真的落库。
 */
@Import({ImFriendServiceImpl.class, ImChannelMessageServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class ImSelfAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private ImFriendServiceImpl friendService;

    @Resource
    private ImChannelMessageServiceImpl channelMessageService;

    @Resource
    private ImFriendMapper friendMapper;

    @Resource
    private ImChannelMessageMapper channelMessageMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private ImWebSocketService webSocketService;
    @MockitoBean
    private ImPrivateMessageService privateMessageService;
    @MockitoBean
    private ImChannelMaterialService channelMaterialService;
    @MockitoBean
    private ImConversationReadService conversationReadService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testBlockFriend_writesOneAuditRow() {
        login();
        ImFriendDO friend = randomPojo(ImFriendDO.class, o -> {
            o.setUserId(LOGIN_USER_ID);
            o.setFriendUserId(2048L);
            o.setStatus(0);
            o.setBlocked(false);
            o.setAddSource(1);
            o.setSilent(false);
            o.setPinned(false);
        });
        friendMapper.insert(friend);

        friendService.blockFriend(LOGIN_USER_ID, 2048L);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("IM 好友", row.getType());
        assertEquals("拉黑好友", row.getSubType());
        assertEquals(2048L, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    @Test
    public void testReadChannelMessages_writesOneAuditRow() {
        login();
        ImChannelMessageDO message = randomPojo(ImChannelMessageDO.class, o -> {
            o.setChannelId(99L);
            o.setReceiverUserIds(null);
            o.setType(1);
            o.setContent("hello");
        });
        channelMessageMapper.insert(message);
        when(conversationReadService.updateConversationReadPosition(anyLong(), any(), anyLong(), anyLong()))
                .thenReturn(true);

        channelMessageService.readChannelMessages(LOGIN_USER_ID, 99L, message.getId());

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("IM 频道消息", row.getType());
        assertEquals("已读频道消息", row.getSubType());
        assertEquals(99L, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
