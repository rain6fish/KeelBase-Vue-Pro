package cn.iocoder.yudao.module.pms.service.kb.content;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.pms.controller.admin.kb.content.vo.permission.PmsKnowledgeContentPermissionUpdateReqVO;
import cn.iocoder.yudao.module.pms.dal.dataobject.kb.content.PmsKnowledgeContentPermissionDO;
import cn.iocoder.yudao.module.pms.dal.dataobject.kb.library.PmsKnowledgeLibraryDO;
import cn.iocoder.yudao.module.pms.dal.mysql.kb.content.PmsKnowledgeContentPermissionMapper;
import cn.iocoder.yudao.module.pms.enums.kb.content.PmsKnowledgeContentLevelEnum;
import cn.iocoder.yudao.module.pms.service.kb.library.PmsKnowledgeLibraryMemberService;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.api.permission.PermissionApi;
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

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * PMS knowledge content-permission update audit behaviour test: reads actual rows in {@code system_operate_log},
 * proving {@code @LogRecord} persists instead of only annotating.
 *
 * PMS 知识内容协作权限更新端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，而不是只断言注解文本。
 */
@Import({PmsKnowledgeContentPermissionServiceImpl.class, OperateLogServiceImpl.class,
        OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class PmsKnowledgeContentPermissionAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final Long LIBRARY_ID = 100L;
    private static final Long CREATOR_USER_ID = 900L;

    @Resource
    private PmsKnowledgeContentPermissionService permissionService;

    @Resource
    private PmsKnowledgeContentPermissionMapper permissionMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private PmsKnowledgeLibraryMemberService libraryMemberService;
    @MockitoBean
    private PmsKnowledgeFolderService folderService;
    @MockitoBean
    private PmsKnowledgeDocumentService documentService;
    @MockitoBean
    private AdminUserApi adminUserApi;
    @MockitoBean
    private DeptApi deptApi;
    @MockitoBean
    private PermissionApi permissionApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateContentPermission_writesAuditRow() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());

        // mock 数据：一条协作权限，创建人为 CREATOR_USER_ID
        PmsKnowledgeContentPermissionDO permission = new PmsKnowledgeContentPermissionDO().setLibraryId(LIBRARY_ID)
                .setOpenStatus(true).setOpenLevel(PmsKnowledgeContentLevelEnum.PREVIEW.getLevel());
        permission.setCreator(String.valueOf(CREATOR_USER_ID));
        permissionMapper.insert(permission);
        // mock 方法：知识库公开可读，当前用户是库管理员
        when(libraryMemberService.validateLibraryReadable(LIBRARY_ID, LOGIN_USER_ID))
                .thenReturn(new PmsKnowledgeLibraryDO().setId(LIBRARY_ID).setOpenStatus(true));
        when(libraryMemberService.isLibraryAdmin(LIBRARY_ID, LOGIN_USER_ID)).thenReturn(true);

        // 调用 update：公开改为私有，加一个用户协作者
        PmsKnowledgeContentPermissionUpdateReqVO updateReqVO = new PmsKnowledgeContentPermissionUpdateReqVO()
                .setId(permission.getId()).setOpenStatus(false)
                .setOpenLevel(PmsKnowledgeContentLevelEnum.PREVIEW.getLevel())
                .setMembers(Collections.singletonList(new PmsKnowledgeContentPermissionUpdateReqVO.Member()
                        .setUserId(20L).setLevel(PmsKnowledgeContentLevelEnum.EDIT.getLevel())));
        permissionService.updateContentPermission(updateReqVO, LOGIN_USER_ID);

        // 断言 system_operate_log 真的落了一行，biz_id 指向协作权限编号
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(permission.getId(), row.getBizId());
        assertEquals("PMS 知识内容协作权限", row.getType());
        assertEquals("更新知识内容协作权限", row.getSubType());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertTrue(row.getAction().contains(String.valueOf(permission.getId())),
                "action 应包含协作权限编号: " + row.getAction());
    }

}
