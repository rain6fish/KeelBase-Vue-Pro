package cn.iocoder.yudao.module.system.service.sms;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.controller.admin.sms.vo.channel.SmsChannelSaveReqVO;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.dataobject.sms.SmsChannelDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.dal.mysql.sms.SmsChannelMapper;
import cn.iocoder.yudao.module.system.framework.sms.core.client.SmsClientFactory;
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
 * 短信渠道更新的业务审计行为测试：断言 {@code system_operate_log} 真落行且 action 不含短信密钥。
 * // Audit behaviour test for SMS channel update: asserts a real row whose action never carries the API keys.
 */
@Import({SmsChannelServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class SmsChannelServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private SmsChannelServiceImpl smsChannelService;

    @Resource
    private SmsChannelMapper smsChannelMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private SmsClientFactory smsClientFactory;
    @MockitoBean
    private SmsTemplateService smsTemplateService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateSmsChannel_writesAuditRowWithoutSecret() {
        // 准备数据：一条已有的短信渠道
        SmsChannelDO channel = randomPojo(SmsChannelDO.class, o -> {
            o.setSignature("KeelBase");
            o.setCode("ALIYUN");
            o.setApiKey("old-api-key");
            o.setApiSecret("old-api-secret");
        });
        smsChannelMapper.insert(channel);
        mockLoginUser();

        // 调用：更新密钥
        String newApiKey = "new-api-key-must-not-be-logged";
        SmsChannelSaveReqVO updateReqVO = BeanUtils.toBean(channel, SmsChannelSaveReqVO.class)
                .setApiKey(newApiKey)
                .setApiSecret("new-api-secret-must-not-be-logged");
        smsChannelService.updateSmsChannel(updateReqVO);

        // 断言：system_operate_log 真落一行
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(channel.getId(), row.getBizId());
        assertEquals("SYSTEM 短信渠道", row.getType());
        assertEquals("更新短信渠道", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        // action 只记签名、渠道编码、状态与「密钥已更新」，不含任何密钥原文
        assertTrue(row.getAction().contains("KeelBase"), row.getAction());
        assertTrue(row.getAction().contains("ALIYUN"), row.getAction());
        assertTrue(row.getAction().contains("密钥已更新"), row.getAction());
        assertFalse(row.getAction().contains(newApiKey), row.getAction());
        assertFalse(row.getAction().contains("old-api-key"), row.getAction());
        assertFalse(row.getAction().contains("new-api-secret-must-not-be-logged"), row.getAction());
    }

    private void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
