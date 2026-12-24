package cn.iocoder.yudao.module.system.service.mail;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.controller.admin.mail.vo.account.MailAccountSaveReqVO;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 邮箱账号创建的业务审计行为测试：断言 {@code system_operate_log} 真落行且 action 不含 SMTP 口令。
 * // Audit behaviour test for mail account creation: asserts a real row whose action never carries the SMTP password.
 */
@Import({MailAccountServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class MailAccountServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private MailAccountServiceImpl mailAccountService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private MailTemplateService mailTemplateService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateMailAccount_writesAuditRowWithoutPassword() {
        // 准备参数
        String password = "smtp-password-must-not-be-logged";
        MailAccountSaveReqVO createReqVO = randomPojo(MailAccountSaveReqVO.class, o -> {
            o.setMail("ops@example.com");
            o.setHost("smtp.example.com");
            o.setPassword(password);
        }).setId(null); // 防止 id 被赋值
        mockLoginUser();

        // 调用
        Long mailAccountId = mailAccountService.createMailAccount(createReqVO);

        // 断言：system_operate_log 真落一行
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(mailAccountId, row.getBizId());
        assertEquals("SYSTEM 邮箱账号", row.getType());
        assertEquals("创建邮箱账号", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        // action 只记邮箱与 SMTP 服务器，不含口令原文
        assertTrue(row.getAction().contains("ops@example.com"), row.getAction());
        assertTrue(row.getAction().contains("smtp.example.com"), row.getAction());
        assertFalse(row.getAction().contains(password), row.getAction());
    }

    private void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
