package cn.iocoder.yudao.module.mp.service;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mp.controller.admin.account.vo.MpAccountCreateReqVO;
import cn.iocoder.yudao.module.mp.controller.admin.message.vo.autoreply.MpAutoReplyCreateReqVO;
import cn.iocoder.yudao.module.mp.dal.dataobject.account.MpAccountDO;
import cn.iocoder.yudao.module.mp.framework.mp.core.MpServiceFactory;
import cn.iocoder.yudao.module.mp.service.account.MpAccountServiceImpl;
import cn.iocoder.yudao.module.mp.service.message.MpAutoReplyServiceImpl;
import cn.iocoder.yudao.module.mp.service.message.MpMessageService;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * Mp audit behaviour test: reads the actual rows in {@code system_operate_log},
 * proving the {@code @LogRecord} annotations on the account and auto-reply writes really persist.
 *
 * 公众号业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明公众号账号与自动回复上的 {@code @LogRecord} 真的落库。
 */
@Import({MpAccountServiceImpl.class, MpAutoReplyServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class MpAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private MpAccountServiceImpl accountService;

    @Resource
    private MpAutoReplyServiceImpl autoReplyService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private MpServiceFactory mpServiceFactory;
    @MockitoBean
    private MpMessageService mpMessageService;
    @MockitoBean
    private jakarta.validation.Validator validator;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateAccount_writesOneAuditRow() {
        login();

        MpAccountCreateReqVO reqVO = new MpAccountCreateReqVO();
        reqVO.setName("公众号");
        reqVO.setAccount("account");
        reqVO.setAppId("wx-" + System.nanoTime());
        reqVO.setAppSecret("secret");
        Long accountId = accountService.createAccount(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("公众号账号", row.getType());
        assertEquals("创建公众号账号", row.getSubType());
        assertEquals(accountId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(accountId)));
    }

    @Test
    public void testCreateAutoReply_writesOneAuditRow() {
        login();
        MpAccountCreateReqVO accountReqVO = new MpAccountCreateReqVO();
        accountReqVO.setName("回复所在公众号");
        accountReqVO.setAccount("account2");
        accountReqVO.setAppId("wx-ar-" + System.nanoTime());
        accountReqVO.setAppSecret("secret");
        Long accountId = accountService.createAccount(accountReqVO);
        operateLogMapper.delete(null);

        MpAutoReplyCreateReqVO reqVO = new MpAutoReplyCreateReqVO();
        reqVO.setAccountId(accountId);
        reqVO.setType(1);
        Long autoReplyId = autoReplyService.createAutoReply(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("公众号自动回复", row.getType());
        assertEquals("创建自动回复", row.getSubType());
        assertEquals(autoReplyId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
