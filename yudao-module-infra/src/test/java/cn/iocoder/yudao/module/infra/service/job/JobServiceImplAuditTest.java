package cn.iocoder.yudao.module.infra.service.job;

import cn.hutool.extra.spring.SpringUtil;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.quartz.core.scheduler.SchedulerManager;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.infra.controller.admin.job.vo.job.JobSaveReqVO;
import cn.iocoder.yudao.module.infra.dal.dataobject.job.JobDO;
import cn.iocoder.yudao.module.infra.dal.mysql.job.JobMapper;
import cn.iocoder.yudao.module.infra.enums.job.JobStatusEnum;
import cn.iocoder.yudao.module.infra.job.job.JobLogCleanJob;
import cn.iocoder.yudao.module.infra.test.AuditLogTestRecorder;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.quartz.SchedulerException;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;

/**
 * Audit behaviour test for the job write endpoints: asserts real rows in {@code system_operate_log},
 * that update-status records the old and new status, and that trigger records the handler name but
 * never the handler parameter.
 *
 * 定时任务写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行、
 * update-status 记录新旧状态、trigger 只记处理器名而不记 handlerParam 原文。
 */
@Import({JobServiceImpl.class, AuditLogTestRecorder.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class JobServiceImplAuditTest extends BaseDbUnitTest {

    private static final String HANDLER_PARAM = "param-sentinel-should-not-be-audited";

    @Resource
    private JobServiceImpl jobService;

    @Resource
    private JobMapper jobMapper;

    @Resource
    private AuditLogTestRecorder auditRecorder;

    @MockitoBean
    private SchedulerManager schedulerManager;

    @MockitoBean
    private JobLogCleanJob jobLogCleanJob;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateJob_writesAuditRow() throws SchedulerException {
        JobSaveReqVO reqVO = randomPojo(JobSaveReqVO.class, o -> {
            o.setName("审计任务");
            o.setHandlerName("auditJobHandler");
            o.setHandlerParam(HANDLER_PARAM);
            o.setCronExpression("0 0/1 * * * ? *");
        }).setId(null);
        mockLoginUser();

        Long jobId;
        try (MockedStatic<SpringUtil> springUtilMockedStatic = mockStatic(SpringUtil.class)) {
            springUtilMockedStatic.when(() -> SpringUtil.getBean(eq(reqVO.getHandlerName())))
                    .thenReturn(jobLogCleanJob);
            jobId = jobService.createJob(reqVO);
        }

        List<AuditLogTestRecorder.AuditRow> rows = auditRecorder.selectRows();
        assertEquals(1, rows.size());
        AuditLogTestRecorder.AuditRow row = rows.get(0);
        assertEquals(jobId, row.bizId());
        assertEquals(Long.valueOf(1024L), row.userId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.userType());
        assertEquals("INFRA 定时任务", row.type());
        assertEquals("创建定时任务", row.subType());
        assertTrue(row.action().contains("审计任务"), "action 应写明任务名: " + row.action());
        assertTrue(row.action().contains("auditJobHandler"), "action 应写明处理器名: " + row.action());
        assertFalse(row.action().contains(HANDLER_PARAM), "action 不应回显 handlerParam: " + row.action());
    }

    @Test
    public void testUpdateJobStatus_writesAuditRowWithOldAndNewStatus() throws SchedulerException {
        JobDO job = randomPojo(JobDO.class, o -> o.setStatus(JobStatusEnum.NORMAL.getStatus())
                .setHandlerParam(HANDLER_PARAM));
        jobMapper.insert(job);
        mockLoginUser();

        jobService.updateJobStatus(job.getId(), JobStatusEnum.STOP.getStatus());

        List<AuditLogTestRecorder.AuditRow> rows = auditRecorder.selectRows();
        assertEquals(1, rows.size());
        AuditLogTestRecorder.AuditRow row = rows.get(0);
        assertEquals(job.getId(), row.bizId());
        assertEquals("INFRA 定时任务", row.type());
        assertEquals("更新定时任务状态", row.subType());
        assertEquals(Long.valueOf(1024L), row.userId());
        assertTrue(row.action().contains(String.valueOf(JobStatusEnum.NORMAL.getStatus())),
                "action 应写明旧状态: " + row.action());
        assertTrue(row.action().contains(String.valueOf(JobStatusEnum.STOP.getStatus())),
                "action 应写明新状态: " + row.action());
        assertFalse(row.action().contains(HANDLER_PARAM), "action 不应回显 handlerParam: " + row.action());
    }

    @Test
    public void testTriggerJob_writesAuditRowWithoutHandlerParam() throws SchedulerException {
        JobDO job = randomPojo(JobDO.class, o -> o.setHandlerName("auditTriggerHandler")
                .setHandlerParam(HANDLER_PARAM));
        jobMapper.insert(job);
        mockLoginUser();

        jobService.triggerJob(job.getId());

        List<AuditLogTestRecorder.AuditRow> rows = auditRecorder.selectRows();
        assertEquals(1, rows.size());
        AuditLogTestRecorder.AuditRow row = rows.get(0);
        assertEquals(job.getId(), row.bizId());
        assertEquals("INFRA 定时任务", row.type());
        assertEquals("触发定时任务", row.subType());
        assertEquals(Long.valueOf(1024L), row.userId());
        assertTrue(row.action().contains("auditTriggerHandler"), "action 应写明处理器名: " + row.action());
        assertFalse(row.action().contains(HANDLER_PARAM), "action 不应回显 handlerParam: " + row.action());
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
