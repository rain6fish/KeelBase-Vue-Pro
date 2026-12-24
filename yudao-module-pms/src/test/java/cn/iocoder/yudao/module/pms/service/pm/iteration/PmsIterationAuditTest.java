package cn.iocoder.yudao.module.pms.service.pm.iteration;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.pms.dal.dataobject.pm.iteration.PmsIterationDO;
import cn.iocoder.yudao.module.pms.dal.dataobject.pm.project.PmsProjectDO;
import cn.iocoder.yudao.module.pms.dal.mysql.pm.iteration.PmsIterationMapper;
import cn.iocoder.yudao.module.pms.enums.pm.iteration.PmsIterationStatusEnum;
import cn.iocoder.yudao.module.pms.enums.pm.project.PmsProjectStatusEnum;
import cn.iocoder.yudao.module.pms.service.pm.project.PmsProjectMemberService;
import cn.iocoder.yudao.module.pms.service.pm.workitem.PmsWorkItemActivityService;
import cn.iocoder.yudao.module.pms.service.pm.workitem.PmsWorkItemService;
import cn.iocoder.yudao.module.pms.service.pm.workitem.PmsWorkItemWorkLogService;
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
 * PMS iteration delete audit behaviour test: reads the actual row in {@code system_operate_log},
 * proving {@code @LogRecord} persists the operator and target iteration instead of the description body.
 *
 * PMS 迭代删除端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，action 记迭代编号、不记迭代描述。
 */
@Import({PmsIterationServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class PmsIterationAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final Long PROJECT_ID = 200L;
    private static final String SECRET_DESCRIPTION = "SECRET-ITERATION-DESCRIPTION-BODY";

    @Resource
    private PmsIterationService iterationService;

    @Resource
    private PmsIterationMapper iterationMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private PmsProjectMemberService projectMemberService;
    @MockitoBean
    private PmsWorkItemService workItemService;
    @MockitoBean
    private PmsWorkItemActivityService workItemActivityService;
    @MockitoBean
    private PmsWorkItemWorkLogService workItemWorkLogService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testDeleteIteration_writesOneAuditRowWithoutDescription() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
        // 准备迭代：处于未开始状态，描述里有哨兵串
        PmsIterationDO iteration = new PmsIterationDO().setProjectId(PROJECT_ID).setName("审计迭代")
                .setStatus(PmsIterationStatusEnum.PLANNED.getStatus()).setSort(1)
                .setDescription(SECRET_DESCRIPTION);
        iterationMapper.insert(iteration);
        // 准备项目校验结果
        when(projectMemberService.validateProjectWritable(PROJECT_ID, LOGIN_USER_ID))
                .thenReturn(new PmsProjectDO().setId(PROJECT_ID).setName("审计项目")
                        .setStatus(PmsProjectStatusEnum.ACTIVE.getStatus()));

        // 调用删除迭代
        iterationService.deleteIteration(iteration.getId(), LOGIN_USER_ID);

        // 断言 system_operate_log 真的落了一行，biz_id 指向该迭代
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("PMS 迭代", row.getType());
        assertEquals("删除迭代", row.getSubType());
        assertEquals(iteration.getId(), row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains("删除了迭代【" + iteration.getId() + "】"));
        assertFalse(row.getAction().contains(SECRET_DESCRIPTION));
    }

}
