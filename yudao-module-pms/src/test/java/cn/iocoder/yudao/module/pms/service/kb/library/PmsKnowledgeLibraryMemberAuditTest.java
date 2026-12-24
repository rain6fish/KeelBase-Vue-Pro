package cn.iocoder.yudao.module.pms.service.kb.library;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.pms.controller.admin.kb.library.vo.member.PmsKnowledgeLibraryUpdateMemberListReqVO;
import cn.iocoder.yudao.module.pms.dal.dataobject.kb.library.PmsKnowledgeLibraryDO;
import cn.iocoder.yudao.module.pms.dal.dataobject.kb.library.PmsKnowledgeLibraryMemberDO;
import cn.iocoder.yudao.module.pms.dal.mysql.kb.library.PmsKnowledgeLibraryMemberMapper;
import cn.iocoder.yudao.module.pms.enums.kb.content.PmsKnowledgeDocumentStatusEnum;
import cn.iocoder.yudao.module.pms.enums.kb.library.PmsKnowledgeLibraryMemberLevelEnum;
import cn.iocoder.yudao.module.pms.service.kb.content.PmsKnowledgeContentPermissionService;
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

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * PMS library member update audit behaviour test: reads the actual row in {@code system_operate_log},
 * proving {@code @LogRecord} persists and the action keeps counts instead of the full member list.
 *
 * PMS 知识库成员更新端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，且 action 只记数量、不铺成员清单。
 */
@Import({PmsKnowledgeLibraryMemberServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class PmsKnowledgeLibraryMemberAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final Long LIBRARY_ID = 100L;

    @Resource
    private PmsKnowledgeLibraryMemberService memberService;

    @Resource
    private PmsKnowledgeLibraryMemberMapper memberMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private PmsKnowledgeLibraryService libraryService;
    @MockitoBean
    private PmsKnowledgeContentPermissionService contentPermissionService;
    @MockitoBean
    private PermissionApi permissionApi;
    @MockitoBean
    private AdminUserApi adminUserApi;
    @MockitoBean
    private DeptApi deptApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateLibraryMemberList_writesOneAuditRowWithCounts() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
        // 准备知识库：存在且处于正常状态，当前用户是管理员（非超管，走成员表校验）
        when(libraryService.getLibrary(LIBRARY_ID)).thenReturn(new PmsKnowledgeLibraryDO().setId(LIBRARY_ID)
                .setStatus(PmsKnowledgeDocumentStatusEnum.NORMAL.getStatus()));
        memberMapper.insert(new PmsKnowledgeLibraryMemberDO().setLibraryId(LIBRARY_ID)
                .setUserId(LOGIN_USER_ID).setLevel(PmsKnowledgeLibraryMemberLevelEnum.ADMIN.getLevel()));

        // 调用更新成员：1 名管理员 + 1 名普通成员
        PmsKnowledgeLibraryUpdateMemberListReqVO reqVO = new PmsKnowledgeLibraryUpdateMemberListReqVO()
                .setLibraryId(LIBRARY_ID)
                .setMembers(List.of(
                        new PmsKnowledgeLibraryUpdateMemberListReqVO.Member().setUserId(20L)
                                .setLevel(PmsKnowledgeLibraryMemberLevelEnum.ADMIN.getLevel()),
                        new PmsKnowledgeLibraryUpdateMemberListReqVO.Member().setUserId(21L)
                                .setLevel(PmsKnowledgeLibraryMemberLevelEnum.MEMBER.getLevel())));
        memberService.updateLibraryMemberList(reqVO, LOGIN_USER_ID);

        // 断言 system_operate_log 真的落了一行，biz_id 指向该知识库
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("PMS 知识库成员", row.getType());
        assertEquals("更新知识库成员", row.getSubType());
        assertEquals(LIBRARY_ID, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains("知识库【100】"));
        assertTrue(row.getAction().contains("共 2 项"));
        assertTrue(row.getAction().contains("管理员 1 项"));
    }

    @Test
    public void testExitLibrary_writesOneAuditRow() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
        // 准备公开知识库：存在且正常，当前用户是普通成员
        when(libraryService.getLibrary(LIBRARY_ID)).thenReturn(new PmsKnowledgeLibraryDO().setId(LIBRARY_ID)
                .setStatus(PmsKnowledgeDocumentStatusEnum.NORMAL.getStatus()).setOpenStatus(true));
        memberMapper.insert(new PmsKnowledgeLibraryMemberDO().setLibraryId(LIBRARY_ID)
                .setUserId(LOGIN_USER_ID).setLevel(PmsKnowledgeLibraryMemberLevelEnum.MEMBER.getLevel()));

        // 主动退出知识库
        memberService.exitLibrary(LIBRARY_ID, LOGIN_USER_ID);

        // 断言 system_operate_log 真的落了一行，biz_id 指向该知识库
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("PMS 知识库成员", row.getType());
        assertEquals("退出知识库", row.getSubType());
        assertEquals(LIBRARY_ID, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains("知识库【100】"));
    }

}
