package cn.iocoder.yudao.module.pms.service.kb.content;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.pms.controller.admin.kb.content.vo.document.PmsKnowledgeDocumentCreateReqVO;
import cn.iocoder.yudao.module.pms.dal.dataobject.kb.content.PmsKnowledgeDocumentDO;
import cn.iocoder.yudao.module.pms.dal.dataobject.kb.library.PmsKnowledgeLibraryDO;
import cn.iocoder.yudao.module.pms.dal.mysql.kb.content.PmsKnowledgeDocumentMapper;
import cn.iocoder.yudao.module.pms.enums.kb.content.PmsKnowledgeDocumentTypeEnum;
import cn.iocoder.yudao.module.pms.service.kb.interaction.PmsKnowledgeFavoriteService;
import cn.iocoder.yudao.module.pms.service.kb.interaction.PmsKnowledgeViewRecordService;
import cn.iocoder.yudao.module.pms.service.kb.library.PmsKnowledgeLibraryMemberService;
import cn.iocoder.yudao.module.pms.service.kb.recycle.PmsKnowledgeRecycleService;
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
 * PMS knowledge document create audit behaviour test: reads the actual row in {@code system_operate_log},
 * proving {@code @LogRecord} persists instead of only annotating.
 *
 * PMS 知识库文档创建端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，而不是只断言注解文本。
 */
@Import({PmsKnowledgeDocumentServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class PmsKnowledgeDocumentAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;
    private static final Long LIBRARY_ID = 100L;
    private static final Long PERMISSION_ID = 77L;

    @Resource
    private PmsKnowledgeDocumentService documentService;

    @Resource
    private PmsKnowledgeDocumentMapper documentMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private PmsKnowledgeLibraryMemberService libraryMemberService;
    @MockitoBean
    private PmsKnowledgeContentPermissionService contentPermissionService;
    @MockitoBean
    private PmsKnowledgeFolderService folderService;
    @MockitoBean
    private PmsKnowledgeDocumentLabelService documentLabelService;
    @MockitoBean
    private PmsKnowledgeFavoriteService favoriteService;
    @MockitoBean
    private PmsKnowledgeViewRecordService viewRecordService;
    @MockitoBean
    private PmsKnowledgeRecycleService recycleService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateDocument_writesOneAuditRow() {
        // 准备登录用户：审计行的 user_id 取它
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
        // 准备知识库权限：可读、可写，根目录没有可继承的权限
        when(libraryMemberService.validateLibraryReadable(LIBRARY_ID, LOGIN_USER_ID))
                .thenReturn(new PmsKnowledgeLibraryDO().setId(LIBRARY_ID));
        when(libraryMemberService.validateLibraryWritable(LIBRARY_ID, LOGIN_USER_ID))
                .thenReturn(new PmsKnowledgeLibraryDO().setId(LIBRARY_ID));
        when(contentPermissionService.createDefaultContentPermission(LIBRARY_ID, LOGIN_USER_ID))
                .thenReturn(PERMISSION_ID);

        // 调用创建文档
        PmsKnowledgeDocumentCreateReqVO reqVO = new PmsKnowledgeDocumentCreateReqVO()
                .setLibraryId(LIBRARY_ID).setFolderId(PmsKnowledgeDocumentDO.FOLDER_ID_ROOT)
                .setParentId(PmsKnowledgeDocumentDO.PARENT_ID_ROOT).setTitle("产品说明")
                .setType(PmsKnowledgeDocumentTypeEnum.RICH_TEXT.getType()).setContent("SECRET-DOC-BODY");
        Long documentId = documentService.createDocument(reqVO, LOGIN_USER_ID);

        // 断言 system_operate_log 真的落了一行，biz_id 指向新文档
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("PMS 知识库文档", row.getType());
        assertEquals("创建知识文档", row.getSubType());
        assertEquals(documentId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains("产品说明"));
        // 正文一律不进 action
        assertFalse(row.getAction().contains("SECRET-DOC-BODY"));
    }

}
