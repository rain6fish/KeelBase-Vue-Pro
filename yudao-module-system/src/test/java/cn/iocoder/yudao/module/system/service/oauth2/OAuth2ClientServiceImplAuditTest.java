package cn.iocoder.yudao.module.system.service.oauth2;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.controller.admin.oauth2.vo.client.OAuth2ClientSaveReqVO;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.dataobject.oauth2.OAuth2ClientDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.dal.mysql.oauth2.OAuth2ClientMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomPojo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * OAuth2 客户端更新的业务审计行为测试：断言 {@code system_operate_log} 真落行且 action 不含密钥原文。
 * // Audit behaviour test for OAuth2 client update: asserts a real row whose action never carries the secret.
 */
@Import({OAuth2ClientServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OAuth2ClientServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private OAuth2ClientServiceImpl oAuth2ClientService;

    @Resource
    private OAuth2ClientMapper oAuth2ClientMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateOAuth2Client_writesAuditRowWithoutSecret() {
        // 准备数据：一条已有的 OAuth2 客户端
        OAuth2ClientDO client = randomPojo(OAuth2ClientDO.class, o -> {
            o.setName("third-party-portal");
            o.setClientId("portal-client");
            o.setSecret("old-secret-value");
        });
        oAuth2ClientMapper.insert(client);
        mockLoginUser();

        // 调用：更新密钥
        String newSecret = "new-secret-must-not-be-logged";
        OAuth2ClientSaveReqVO updateReqVO = BeanUtils.toBean(client, OAuth2ClientSaveReqVO.class)
                .setSecret(newSecret);
        oAuth2ClientService.updateOAuth2Client(updateReqVO);

        // 断言：system_operate_log 真落一行
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(client.getId(), row.getBizId());
        assertEquals("SYSTEM OAuth2 客户端", row.getType());
        assertEquals("更新 OAuth2 客户端", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        // action 只记名称、客户端编号与「密钥已更新」，不含任何密钥原文
        assertTrue(row.getAction().contains("third-party-portal"), row.getAction());
        assertTrue(row.getAction().contains("portal-client"), row.getAction());
        assertTrue(row.getAction().contains("密钥已更新"), row.getAction());
        assertFalse(row.getAction().contains(newSecret), row.getAction());
        assertFalse(row.getAction().contains("old-secret-value"), row.getAction());
    }

    private void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
