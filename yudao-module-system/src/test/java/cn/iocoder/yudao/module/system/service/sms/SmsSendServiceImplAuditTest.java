package cn.iocoder.yudao.module.system.service.sms;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.dataobject.sms.SmsChannelDO;
import cn.iocoder.yudao.module.system.dal.dataobject.sms.SmsTemplateDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.mq.producer.sms.SmsProducer;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import cn.iocoder.yudao.module.system.service.member.MemberService;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * 管理后台发送短信的业务审计行为测试：断言 {@code system_operate_log} 真落行，且 action 不记手机号。
 * // Audit behaviour test for the admin SMS send entry: asserts a real row whose action never carries the mobile.
 */
@Import({SmsSendServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class SmsSendServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private SmsSendServiceImpl smsSendService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private AdminUserService adminUserService;
    @MockitoBean
    private MemberService memberService;
    @MockitoBean
    private SmsChannelService smsChannelService;
    @MockitoBean
    private SmsTemplateService smsTemplateService;
    @MockitoBean
    private SmsLogService smsLogService;
    @MockitoBean
    private SmsProducer smsProducer;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testSendSingleSmsByAdmin_writesAuditRowWithoutMobile() {
        // 准备模板与渠道
        String mobile = "13800138000";
        String templateCode = "SMS_LOGIN";
        SmsTemplateDO template = new SmsTemplateDO();
        template.setId(10L);
        template.setStatus(CommonStatusEnum.ENABLE.getStatus());
        template.setChannelId(1L);
        template.setApiTemplateId("API-1");
        template.setContent("验证码 {code}");
        template.setParams(new ArrayList<>());
        when(smsTemplateService.getSmsTemplateByCodeFromCache(eq(templateCode))).thenReturn(template);
        SmsChannelDO channel = new SmsChannelDO();
        channel.setId(1L);
        channel.setStatus(CommonStatusEnum.ENABLE.getStatus());
        when(smsChannelService.getSmsChannel(eq(1L))).thenReturn(channel);
        when(smsTemplateService.formatSmsTemplateContent(anyString(), any())).thenReturn("验证码 1234");
        // mock 发送日志编号
        long sendLogId = 500L;
        when(smsLogService.createSmsLog(any(), any(), any(), any(), any(), any(), any())).thenReturn(sendLogId);
        mockLoginUser();

        // 调用管理端入口
        Long result = smsSendService.sendSingleSmsByAdmin(mobile, templateCode, Map.of());

        // 断言：system_operate_log 真落一行，bizId 为投递日志编号
        assertEquals(Long.valueOf(sendLogId), result);
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(Long.valueOf(sendLogId), row.getBizId());
        assertEquals("SYSTEM 短信模板", row.getType());
        assertEquals("发送短信", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        // action 只记模板编码与接收人数，不含手机号
        assertTrue(row.getAction().contains(templateCode), row.getAction());
        assertTrue(row.getAction().contains("1 个接收人"), row.getAction());
        assertFalse(row.getAction().contains(mobile), row.getAction());
    }

    private void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
