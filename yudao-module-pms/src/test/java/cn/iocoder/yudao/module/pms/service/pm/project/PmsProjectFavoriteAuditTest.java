package cn.iocoder.yudao.module.pms.service.pm.project;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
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
import java.util.Set;

import static java.util.stream.Collectors.toSet;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PMS project favourite audit behaviour test: reads the actual rows in {@code system_operate_log},
 * proving {@code @LogRecord} persists instead of only annotating.
 *
 * PMS 项目收藏端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，而不是只断言注解文本。
 */
@Import({PmsProjectFavoriteServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class PmsProjectFavoriteAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final Long PROJECT_ID = 77L;

    @Resource
    private PmsProjectFavoriteService projectFavoriteService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private PmsProjectMemberService projectMemberService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateAndDeleteFavorite_writeTwoAuditRows() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());

        // 收藏再取消收藏
        projectFavoriteService.createProjectFavorite(PROJECT_ID, LOGIN_USER_ID);
        projectFavoriteService.deleteProjectFavorite(PROJECT_ID, LOGIN_USER_ID);

        // 断言 system_operate_log 真的落了两行，biz_id 指向该项目的收藏关系主体
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(2, rows.size());
        assertTrue(rows.stream().allMatch(row -> PROJECT_ID.equals(row.getBizId())));
        assertEquals(Set.of("收藏项目", "取消收藏项目"),
                rows.stream().map(OperateLogDO::getSubType).collect(toSet()));
        rows.forEach(row -> {
            assertEquals("PMS 项目收藏", row.getType());
            assertEquals(LOGIN_USER_ID, row.getUserId());
            assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
            assertTrue(row.getAction().contains("项目【77】"));
        });
    }

}
