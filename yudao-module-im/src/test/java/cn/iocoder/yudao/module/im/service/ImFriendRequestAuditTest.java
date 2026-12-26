package cn.iocoder.yudao.module.im.service;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.im.dal.dataobject.friend.ImFriendRequestDO;
import cn.iocoder.yudao.module.im.dal.mysql.friend.ImFriendRequestMapper;
import cn.iocoder.yudao.module.im.framework.config.ImProperties;
import cn.iocoder.yudao.module.im.service.friend.ImFriendRequestServiceImpl;
import cn.iocoder.yudao.module.im.service.friend.ImFriendService;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * IM friend-request audit behaviour test: the user-side accept writes a row, while the
 * machine-side auto-accept shares the same logic but must not write one (its operator
 * would be the applicant, not the actor).
 *
 * IM 好友申请业务审计行为测试：用户侧同意落一行；机器侧自动通过共用同一段逻辑，
 * 但不得落行（否则操作人会被记成申请人，而不是实际动作方）。
 */
@Import({ImFriendRequestServiceImpl.class, ImProperties.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class ImFriendRequestAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private ImFriendRequestServiceImpl friendRequestService;

    @Resource
    private ImFriendRequestMapper friendRequestMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private ImFriendService friendService;
    @MockitoBean
    private ImWebSocketService webSocketService;
    @MockitoBean
    private AdminUserApi adminUserApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testAgreeByUser_writesOneRow_butAutoAcceptWritesNone() {
        login();
        ImFriendRequestDO userHandled = insertPending(2048L);
        friendRequestService.agreeFriendRequest(LOGIN_USER_ID, userHandled.getId());

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        assertEquals("同意好友申请", rows.get(0).getSubType());
        assertEquals(userHandled.getId(), rows.get(0).getBizId());
        assertEquals(LOGIN_USER_ID, rows.get(0).getUserId());

        // 机器路径：同样的库内动作，不新增审计行
        ImFriendRequestDO systemHandled = insertPending(4096L);
        friendRequestService.agreeFriendRequestBySystem(LOGIN_USER_ID, systemHandled.getId());
        assertEquals(1, operateLogMapper.selectList(null).size());
    }

    private ImFriendRequestDO insertPending(Long fromUserId) {
        ImFriendRequestDO request = new ImFriendRequestDO().setFromUserId(fromUserId)
                .setToUserId(LOGIN_USER_ID).setHandleResult(0);
        friendRequestMapper.insert(request);
        return request;
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
