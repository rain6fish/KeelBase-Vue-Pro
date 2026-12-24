package cn.iocoder.yudao.module.ai1.service.session;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.ai1.controller.admin.session.vo.message.Ai1SessionMessageSendReqVO;
import cn.iocoder.yudao.module.ai1.dal.dataobject.session.Ai1SessionDO;
import cn.iocoder.yudao.module.ai1.dal.dataobject.session.Ai1SessionMessageDO;
import cn.iocoder.yudao.module.ai1.dal.mysql.session.Ai1SessionMessageMapper;
import cn.iocoder.yudao.module.ai1.enums.session.Ai1SessionMessageRoleEnum;
import cn.iocoder.yudao.module.ai1.enums.session.Ai1SessionMessageStatusEnum;
import cn.iocoder.yudao.module.ai1.harness.session.Ai1SessionStreamTool;
import cn.iocoder.yudao.module.ai1.harness.session.Ai1TranscriptListener;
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
import org.springframework.context.annotation.Bean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * ai1 streaming-chat audit behaviour test: the row is written by {@code createRoundMessages}, which the stream
 * endpoint reaches through {@code getSelf()}, so a call writes one row and the prompt text never reaches it.
 *
 * ai1 流式对话的业务审计行为测试：行由 {@code createRoundMessages} 写入（流式端点经 {@code getSelf()} 到达它），
 * 一次调用落一行，提问原文不进入 action。
 */
@Import({Ai1SessionMessageServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class, Ai1SessionMessageAuditTest.ListenersConfig.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class Ai1SessionMessageAuditTest extends BaseDbUnitTest {

    // 服务以 @Autowired(required=true) 注入监听器列表，测试切片里补一个空的
    @TestConfiguration
    public static class ListenersConfig {
        @Bean
        public List<Ai1TranscriptListener> transcriptListeners() {
            return List.of();
        }
    }

    private static final Long LOGIN_USER_ID = 1024L;
    private static final Long SESSION_ID = 100L;

    @Resource
    private Ai1SessionMessageService sessionMessageService;

    @Resource
    private Ai1SessionMessageMapper sessionMessageMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private Ai1SessionService sessionService;
    @MockitoBean
    private Ai1AgentService agentService;
    @MockitoBean
    private Ai1SessionStreamTool sessionStreamTool;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testSendStream_writesOneAuditRowWithoutPrompt() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
        // 准备会话与流式工具
        when(sessionService.validateSessionMy(LOGIN_USER_ID, SESSION_ID)).thenReturn(new Ai1SessionDO()
                .setId(SESSION_ID).setAgentId(900L).setTitle(Ai1SessionDO.TITLE_DEFAULT));
        when(sessionStreamTool.open(anyLong(), any())).thenReturn(new SseEmitter());

        // 调用流式对话
        sessionMessageService.sendSessionMessageStream(LOGIN_USER_ID,
                new Ai1SessionMessageSendReqVO().setSessionId(SESSION_ID).setContent("SECRET-PROMPT"));

        // 断言用户消息与助手占位落库
        assertEquals(2, sessionMessageMapper.selectCountBySessionId(SESSION_ID));
        // 断言 system_operate_log 真的落了一行，biz_id 指向会话
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("AI1 会话消息", row.getType());
        assertEquals("发起流式对话", row.getSubType());
        assertEquals(SESSION_ID, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains("会话【100】"));
        // 提问原文一律不进 action
        assertFalse(row.getAction().contains("SECRET-PROMPT"));
    }

    @Test
    public void testResumeStream_writesOneAuditRowWithoutAnswer() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
        // 准备生成中的助手消息，续流不重新生成
        Ai1SessionMessageDO message = new Ai1SessionMessageDO().setSessionId(SESSION_ID)
                .setRole(Ai1SessionMessageRoleEnum.ASSISTANT.getRole())
                .setContent("SECRET-ANSWER")
                .setStatus(Ai1SessionMessageStatusEnum.GENERATING.getStatus());
        sessionMessageMapper.insert(message);
        when(sessionStreamTool.open(anyLong(), any())).thenReturn(new SseEmitter());

        // 调用续流
        sessionMessageService.resumeSessionMessageStream(LOGIN_USER_ID, message.getId(), "0");

        // 断言 system_operate_log 真的落了一行，biz_id 指向消息
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("AI1 会话消息", row.getType());
        assertEquals("恢复流式对话", row.getSubType());
        assertEquals(message.getId(), row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains("消息【" + message.getId() + "】"));
        // 回复正文一律不进 action
        assertFalse(row.getAction().contains("SECRET-ANSWER"));
    }

}
