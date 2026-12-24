package cn.iocoder.yudao.module.oa.service.mail;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.oa.controller.admin.mail.vo.message.OaMailMessageSaveReqVO;
import cn.iocoder.yudao.module.oa.dal.dataobject.mail.OaMailAccountDO;
import cn.iocoder.yudao.module.oa.dal.mysql.mail.OaMailMessageMapper;
import cn.iocoder.yudao.module.oa.enums.mail.OaMailFolderTypeEnum;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.search.HeaderTerm;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for the mail-send endpoint: asserts a real row in system_operate_log.
 * 邮件发送接口的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({OaMailMessageServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaMailSendAuditTest extends BaseDbUnitTest {

    @Resource
    private OaMailMessageService mailMessageService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private OaMailMessageMapper mailMessageMapper;
    @MockitoBean
    private OaMailAccountService mailAccountService;
    @MockitoBean
    private OaMailFolderService mailFolderService;
    @MockitoBean
    private OaMailMessageClient mailMessageClient;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testSendMailMessage_writesOneAuditRow() throws Exception {
        // 账号与待发邮件
        OaMailAccountDO account = new OaMailAccountDO().setId(300L);
        OaMailMessageSaveReqVO reqVO = new OaMailMessageSaveReqVO();
        reqVO.setAccountId(300L);
        reqVO.setRecipients(List.of("recipient@example.com"));
        reqVO.setSubject("test");
        reqVO.setContent("<p>hello</p>");
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailAccountService.lockMailAccount(eq(300L), eq(1024L))).thenReturn(account);
        when(mailMessageClient.createMessage(any(), any(), eq(true))).thenReturn(message);
        // 已发送文件夹的远端交互全部走 mock
        Store store = mock(Store.class);
        Folder sentFolder = mock(Folder.class);
        when(mailMessageClient.openStore(any())).thenReturn(store);
        when(mailMessageClient.getFolders(store)).thenReturn(
                Map.of(OaMailFolderTypeEnum.SENT.getType(), "Sent"));
        when(store.getFolder("Sent")).thenReturn(sentFolder);
        when(sentFolder.search(any(HeaderTerm.class))).thenReturn(new Message[0]);
        when(sentFolder.isOpen()).thenReturn(false);
        mockLoginUser();

        mailMessageService.sendMailMessage(reqVO, 1024L);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(Long.valueOf(300L), row.getBizId());
        assertEquals("OA 邮件", row.getType());
        assertEquals("发送邮件", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertTrue(row.getAction().contains("1"), "action 应写明收件人数: " + row.getAction());
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
