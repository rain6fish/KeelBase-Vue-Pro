package cn.iocoder.yudao.module.infra.service.logger;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.infra.dal.dataobject.logger.ApiErrorLogDO;
import cn.iocoder.yudao.module.infra.dal.mysql.logger.ApiErrorLogMapper;
import cn.iocoder.yudao.module.infra.enums.logger.ApiErrorLogProcessStatusEnum;
import cn.iocoder.yudao.module.infra.test.AuditLogTestRecorder;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Audit behaviour test for the api-error-log process endpoint: asserts a real row in system_operate_log.
 * 接口错误日志「标记处理」端点的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({ApiErrorLogServiceImpl.class, AuditLogTestRecorder.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class ApiErrorLogAuditTest extends BaseDbUnitTest {

    @Resource
    private ApiErrorLogService apiErrorLogService;

    @Resource
    private ApiErrorLogMapper apiErrorLogMapper;

    @Resource
    private AuditLogTestRecorder auditRecorder;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateProcess_writesOneAuditRow() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());

        ApiErrorLogDO errorLog = ApiErrorLogDO.builder()
                .traceId("trace-1").userId(1L).userType(UserTypeEnum.ADMIN.getValue())
                .applicationName("unit-test").requestMethod("GET").requestUrl("/demo")
                .requestParams("{}").userIp("127.0.0.1").userAgent("junit")
                .exceptionTime(LocalDateTime.now())
                .exceptionName("RuntimeException").exceptionMessage("boom")
                .exceptionRootCauseMessage("boom").exceptionStackTrace("stack")
                .exceptionClassName("java.lang.RuntimeException").exceptionFileName("Demo.java")
                .exceptionMethodName("run").exceptionLineNumber(1)
                .processStatus(ApiErrorLogProcessStatusEnum.INIT.getStatus())
                .build();
        apiErrorLogMapper.insert(errorLog);
        apiErrorLogService.updateApiErrorLogProcess(errorLog.getId(),
                ApiErrorLogProcessStatusEnum.DONE.getStatus(), 1024L);

        List<AuditLogTestRecorder.AuditRow> rows = auditRecorder.selectRows();
        assertEquals(1, rows.size());
        AuditLogTestRecorder.AuditRow row = rows.get(0);
        assertEquals(errorLog.getId(), row.bizId());
        assertEquals(Long.valueOf(1024L), row.userId());
        assertEquals("INFRA 接口错误日志", row.type());
    }

}
