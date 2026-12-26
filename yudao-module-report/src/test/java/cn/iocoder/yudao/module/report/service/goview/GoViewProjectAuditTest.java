package cn.iocoder.yudao.module.report.service.goview;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.report.controller.admin.goview.vo.project.GoViewProjectCreateReqVO;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Report audit behaviour test: reads the actual rows in {@code system_operate_log},
 * proving the {@code @LogRecord} annotations on GoView project writes really persist.
 *
 * 报表业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 GoView 项目上的 {@code @LogRecord} 真的落库。
 */
@Import({GoViewProjectServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class GoViewProjectAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private GoViewProjectService projectService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateProject_writesOneAuditRow() {
        login();

        GoViewProjectCreateReqVO reqVO = new GoViewProjectCreateReqVO();
        reqVO.setName("项目-" + System.nanoTime());
        Long projectId = projectService.createProject(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("报表 GoView 项目", row.getType());
        assertEquals("创建项目", row.getSubType());
        assertEquals(projectId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(projectId)));
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
