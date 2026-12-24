package cn.iocoder.yudao.module.oa.service.file;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.oa.dal.mysql.file.OaFileFavoriteMapper;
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

/**
 * Audit behaviour test for the two cloud-drive favourite endpoints: asserts real rows in system_operate_log.
 * 云盘收藏两个写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({OaFileFavoriteServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaFileFavoriteAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private OaFileFavoriteService fileFavoriteService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private OaFileFavoriteMapper fileFavoriteMapper;
    @MockitoBean
    private OaFileNodeService fileNodeService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateAndDeleteFavorite_writeTwoAuditRows() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());

        fileFavoriteService.createFileFavorite(123L, LOGIN_USER_ID);
        fileFavoriteService.deleteFileFavorite(123L, LOGIN_USER_ID);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(2, rows.size());
        rows.forEach(row -> {
            assertEquals("OA 云盘收藏", row.getType());
            assertEquals(123L, row.getBizId());
            assertEquals(LOGIN_USER_ID, row.getUserId());
        });
        assertEquals("收藏云盘节点", rows.stream()
                .filter(row -> "收藏云盘节点".equals(row.getSubType())).findFirst().orElseThrow().getSubType());
        assertEquals("取消收藏云盘节点", rows.stream()
                .filter(row -> "取消收藏云盘节点".equals(row.getSubType())).findFirst().orElseThrow().getSubType());
    }

}
