package cn.iocoder.yudao.module.ai1.service.session;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.ai1.controller.admin.session.vo.session.Ai1SessionCreateMyReqVO;
import cn.iocoder.yudao.module.ai1.controller.admin.session.vo.session.Ai1SessionUpdateMyReqVO;
import cn.iocoder.yudao.module.ai1.dal.dataobject.session.Ai1SessionDO;
import cn.iocoder.yudao.module.ai1.dal.dataobject.session.Ai1SessionMessageDO;
import cn.iocoder.yudao.module.ai1.dal.mysql.session.Ai1SessionMapper;
import cn.iocoder.yudao.module.ai1.dal.mysql.session.Ai1SessionMessageMapper;
import cn.iocoder.yudao.module.ai1.enums.session.Ai1SessionMessageRoleEnum;
import cn.iocoder.yudao.module.ai1.enums.session.Ai1SessionMessageStatusEnum;
import cn.iocoder.yudao.module.ai1.service.agent.Ai1AgentService;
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

import static cn.iocoder.yudao.framework.test.core.util.AssertUtils.assertServiceException;
import static cn.iocoder.yudao.module.ai1.enums.Ai1ErrorCodeConstants.SESSION_NOT_EXISTS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Audit behaviour test for deleting one's own AI1 session: the row must say how much conversation
 * history left with the session, and must not carry the title or any message content.
 *
 * AI1 会话「删除我的会话」的审计行为测试：行里要说明随会话一起删掉了多少条消息，
 * 且不得带标题或任何消息正文。
 */
@Import({Ai1SessionServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class Ai1SessionAuditTest extends BaseDbUnitTest {

    @Resource
    private Ai1SessionServiceImpl sessionService;
    @Resource
    private Ai1SessionMapper sessionMapper;
    @Resource
    private Ai1SessionMessageMapper sessionMessageMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private Ai1AgentService agentService;
    @MockitoBean
    private Ai1SessionMessageService sessionMessageService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateSessionMy_writesOneRow() {
        mockLoginUser();

        Long sessionId = sessionService.createSessionMy(1024L, new Ai1SessionCreateMyReqVO().setAgentId(7L));

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(sessionId, row.getBizId());
        assertEquals("AI1 会话", row.getType());
        assertEquals("创建我的会话", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertEquals("创建了会话 " + sessionId + "（智能体 7）", row.getAction());
    }

    @Test
    public void testUpdateSessionMy_writesRowWithoutTheTitle() {
        mockLoginUser();
        Long sessionId = insertSession(1024L, "旧标题");
        String title = "我的私密问题";

        sessionService.updateSessionMy(1024L,
                new Ai1SessionUpdateMyReqVO().setId(sessionId).setTitle(title));

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(sessionId, row.getBizId());
        assertEquals("AI1 会话", row.getType());
        assertEquals("更新我的会话标题", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        // The title is the user's own wording: the row says how long it is, never what it says.
        // 标题是用户自己的措辞：行里只说多长，不说写了什么。
        assertTrue(row.getAction().contains(title.length() + " 个字符"));
        assertFalse(row.getAction().contains(title));
        assertEquals(title, sessionMapper.selectById(sessionId).getTitle());
    }

    @Test
    public void testDeleteSessionMy_writesOneRowWithMessageCount() {
        mockLoginUser();
        Long sessionId = insertSession(1024L, "我是谁");
        insertMessage(sessionId, Ai1SessionMessageRoleEnum.USER, "我是谁");
        insertMessage(sessionId, Ai1SessionMessageRoleEnum.ASSISTANT, "你是提问的人");
        insertMessage(sessionId, Ai1SessionMessageRoleEnum.USER, "再说一次");

        sessionService.deleteSessionMy(1024L, sessionId);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(sessionId, row.getBizId());
        assertEquals("AI1 会话", row.getType());
        assertEquals("删除我的会话", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertEquals("删除了会话 " + sessionId + " 及其 3 条消息", row.getAction());
        // The row answers "how much"; it is not a copy of the conversation.
        // 这一行回答的是「多少」，不是对话的副本。
        assertFalse(row.getAction().contains("我是谁"));
        assertFalse(row.getAction().contains("你是提问的人"));
        // Logical delete: the row is still in the table, but no longer selectable.
        // 逻辑删除：行仍在表里，但查询不到。
        assertNull(sessionMapper.selectById(sessionId));
    }

    @Test
    public void testDeleteSessionMy_otherUsersSessionIsRefusedWithoutARow() {
        mockLoginUser();
        Long sessionId = insertSession(2048L, "别人的会话");

        assertServiceException(() -> sessionService.deleteSessionMy(1024L, sessionId), SESSION_NOT_EXISTS);

        assertNotNull(sessionMapper.selectById(sessionId));
        assertTrue(operateLogMapper.selectList(null).isEmpty());
    }

    // ========== 辅助 ==========

    private Long insertSession(Long userId, String title) {
        Ai1SessionDO session = new Ai1SessionDO().setAgentId(1L).setUserId(userId).setTitle(title);
        sessionMapper.insert(session);
        return session.getId();
    }

    private void insertMessage(Long sessionId, Ai1SessionMessageRoleEnum role, String content) {
        sessionMessageMapper.insert(new Ai1SessionMessageDO().setSessionId(sessionId)
                .setRole(role.getRole()).setContent(content)
                .setStatus(Ai1SessionMessageStatusEnum.SUCCESS.getStatus()));
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
