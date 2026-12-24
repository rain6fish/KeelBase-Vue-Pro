package cn.iocoder.yudao.module.oa.service.mail;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.oa.controller.admin.mail.vo.account.OaMailAccountSaveReqVO;
import cn.iocoder.yudao.module.oa.dal.dataobject.mail.OaMailAccountDO;
import cn.iocoder.yudao.module.oa.dal.dataobject.mail.OaMailProviderDO;
import cn.iocoder.yudao.module.oa.dal.mysql.mail.OaMailAccountMapper;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * OA mail-account update audit behaviour test: reads the actual row in {@code system_operate_log} and proves
 * the SMTP credential never reaches the action text.
 *
 * OA 企业邮箱账号更新端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 并断言 SMTP 口令不会进入 action 文本。
 */
@Import({OaMailAccountServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaMailAccountAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final Long PROVIDER_ID = 7L;
    private static final String MAIL = "user@example.com";
    private static final String NEW_PASSWORD = "S3cr3t-SMTP-Passw0rd";

    @Resource
    private OaMailAccountService mailAccountService;

    @Resource(name = "oaMailAccountMapper") // 区分 System 模块的同名 Mapper
    private OaMailAccountMapper mailAccountMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private OaMailProviderService mailProviderService;
    @MockitoBean
    private OaMailMessageClient mailMessageClient;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateMailAccount_writesOneAuditRowWithoutPassword() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
        // 准备已绑定的账号
        OaMailAccountDO account = new OaMailAccountDO().setProviderId(PROVIDER_ID).setMail(MAIL)
                .setUsername(MAIL).setPassword("old-password").setDefaultStatus(false)
                .setStatus(CommonStatusEnum.ENABLE.getStatus());
        account.setCreator(LOGIN_USER_ID.toString());
        mailAccountMapper.insert(account);
        when(mailProviderService.validateMailProviderExists(PROVIDER_ID))
                .thenReturn(new OaMailProviderDO().setId(PROVIDER_ID).setStatus(CommonStatusEnum.ENABLE.getStatus()));

        // 调用更新：密码是本次写入的口令
        OaMailAccountSaveReqVO reqVO = new OaMailAccountSaveReqVO().setId(account.getId())
                .setProviderId(PROVIDER_ID).setMail(MAIL).setUsername(MAIL).setPassword(NEW_PASSWORD)
                .setDefaultStatus(false).setStatus(CommonStatusEnum.ENABLE.getStatus());
        mailAccountService.updateMailAccount(reqVO, LOGIN_USER_ID);

        // 断言 system_operate_log 真的落了一行，biz_id 指向该账号
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("OA 企业邮箱账号", row.getType());
        assertEquals("更新企业邮箱账号", row.getSubType());
        assertEquals(account.getId(), row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(MAIL));
        // 口令与口令字段名一律不进 action
        assertFalse(row.getAction().contains(NEW_PASSWORD));
        assertFalse(row.getAction().contains("old-password"));
        assertFalse(row.getAction().toLowerCase().contains("password"));
    }

}
