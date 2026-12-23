package cn.iocoder.yudao.module.oa.service.file;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.oa.controller.admin.file.vo.permission.OaFilePermissionSaveReqVO;
import cn.iocoder.yudao.module.oa.dal.mysql.file.OaFilePermissionMapper;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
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
 * OA file-permission endpoints audit behaviour test: reads actual rows in {@code system_operate_log},
 * proving {@code @LogRecord} persists instead of only annotating.
 *
 * OA 文件共享权限端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，而不是只断言注解文本。
 */
@Import({OaFilePermissionServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaFilePermissionAuditTest extends BaseDbUnitTest {

    @Resource
    private OaFilePermissionService filePermissionService;

    @Resource
    private OaFilePermissionMapper filePermissionMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private OaFileNodeService fileNodeService;
    @MockitoBean
    private AdminUserApi adminUserApi;
    @MockitoBean
    private DeptApi deptApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testSaveAndDelete_writeOneAuditRowEach() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());

        // 调用 save（新增）与 delete
        OaFilePermissionSaveReqVO reqVO = new OaFilePermissionSaveReqVO().setNodeId(10L)
                .setSubjectType(1).setSubjectId(20L).setLevel(1).setInherit(true);
        Long permissionId = filePermissionService.saveFilePermission(reqVO, 1024L);
        filePermissionService.deleteFilePermission(permissionId, 1024L);

        // 断言 system_operate_log 真的落了两行，biz_id 指向该权限编号
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(2, rows.size());
        assertTrue(rows.stream().allMatch(row -> permissionId.equals(row.getBizId())));
        assertEquals(Set.of("保存文件共享权限", "取消文件共享权限"),
                rows.stream().map(OperateLogDO::getSubType).collect(toSet()));
        rows.forEach(row -> {
            assertEquals("OA 云盘共享权限", row.getType());
            assertEquals(Long.valueOf(1024L), row.getUserId());
            assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        });
    }

}
