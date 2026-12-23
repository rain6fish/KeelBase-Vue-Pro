package cn.iocoder.yudao.module.infra.service.config;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.infra.controller.admin.config.vo.ConfigSaveReqVO;
import cn.iocoder.yudao.module.infra.test.AuditLogTestRecorder;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Audit behaviour test for the config write endpoints: asserts real rows in {@code system_operate_log}
 * and that the action records the key but never the value (values may hold secrets).
 *
 * 参数配置写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行，
 * 且 action 记录键名而不记录键值（键值可能是敏感参数）。
 */
@Import({ConfigServiceImpl.class, AuditLogTestRecorder.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class ConfigServiceImplAuditTest extends BaseDbUnitTest {

    private static final String SECRET_VALUE = "value-should-not-be-audited";

    @Resource
    private ConfigServiceImpl configService;

    @Resource
    private AuditLogTestRecorder auditRecorder;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateConfig_writesAuditRowWithoutValue() {
        ConfigSaveReqVO reqVO = new ConfigSaveReqVO()
                .setCategory("audit")
                .setName("审计参数")
                .setKey("audit.config.key")
                .setValue(SECRET_VALUE)
                .setVisible(false);
        mockLoginUser();

        Long id = configService.createConfig(reqVO);

        List<AuditLogTestRecorder.AuditRow> rows = auditRecorder.selectRows();
        assertEquals(1, rows.size());
        AuditLogTestRecorder.AuditRow row = rows.get(0);
        assertEquals(id, row.bizId());
        assertEquals(Long.valueOf(1024L), row.userId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.userType());
        assertEquals("INFRA 参数配置", row.type());
        assertEquals("创建参数配置", row.subType());
        assertTrue(row.action().contains("审计参数"), "action 应写明名称: " + row.action());
        assertTrue(row.action().contains("audit.config.key"), "action 应写明键名: " + row.action());
        assertFalse(row.action().contains(SECRET_VALUE), "action 不应回显键值: " + row.action());
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
