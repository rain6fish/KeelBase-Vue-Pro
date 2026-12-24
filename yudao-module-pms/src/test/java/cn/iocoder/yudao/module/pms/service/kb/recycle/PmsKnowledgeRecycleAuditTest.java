package cn.iocoder.yudao.module.pms.service.kb.recycle;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.pms.dal.dataobject.kb.content.PmsKnowledgeDocumentDO;
import cn.iocoder.yudao.module.pms.dal.dataobject.kb.library.PmsKnowledgeLibraryDO;
import cn.iocoder.yudao.module.pms.dal.dataobject.kb.recycle.PmsKnowledgeRecycleRecordDO;
import cn.iocoder.yudao.module.pms.dal.mysql.kb.content.PmsKnowledgeDocumentMapper;
import cn.iocoder.yudao.module.pms.dal.mysql.kb.library.PmsKnowledgeLibraryMapper;
import cn.iocoder.yudao.module.pms.dal.mysql.kb.recycle.PmsKnowledgeRecycleRecordMapper;
import cn.iocoder.yudao.module.pms.enums.kb.PmsKnowledgeObjectTypeEnum;
import cn.iocoder.yudao.module.pms.enums.kb.content.PmsKnowledgeDocumentTypeEnum;
import cn.iocoder.yudao.module.pms.service.kb.content.PmsKnowledgeContentPermissionService;
import cn.iocoder.yudao.module.pms.service.kb.content.PmsKnowledgeDocumentLabelService;
import cn.iocoder.yudao.module.pms.service.kb.content.PmsKnowledgeDocumentServiceImpl;
import cn.iocoder.yudao.module.pms.service.kb.content.PmsKnowledgeFolderServiceImpl;
import cn.iocoder.yudao.module.pms.service.kb.interaction.PmsKnowledgeDocumentCommentService;
import cn.iocoder.yudao.module.pms.service.kb.interaction.PmsKnowledgeDocumentLikeService;
import cn.iocoder.yudao.module.pms.service.kb.interaction.PmsKnowledgeDocumentShareService;
import cn.iocoder.yudao.module.pms.service.kb.interaction.PmsKnowledgeFavoriteService;
import cn.iocoder.yudao.module.pms.service.kb.interaction.PmsKnowledgeViewRecordService;
import cn.iocoder.yudao.module.pms.service.kb.library.PmsKnowledgeGroupService;
import cn.iocoder.yudao.module.pms.service.kb.library.PmsKnowledgeLibraryMemberService;
import cn.iocoder.yudao.module.pms.service.kb.library.PmsKnowledgeLibraryServiceImpl;
import cn.iocoder.yudao.module.pms.service.kb.library.PmsKnowledgeLibraryTemplateService;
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

import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomLongId;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomPojo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PMS knowledge recycle restore/permanent-delete audit behaviour test: reads the actual rows in
 * {@code system_operate_log}, proving {@code @LogRecord} persists with the recycle record id and name.
 *
 * PMS 知识库回收站恢复/彻底删除端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，biz_id 指向回收站记录、action 含对象类型与名称。
 */
@Import({PmsKnowledgeRecycleServiceImpl.class, PmsKnowledgeLibraryServiceImpl.class,
        PmsKnowledgeFolderServiceImpl.class, PmsKnowledgeDocumentServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class PmsKnowledgeRecycleAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private PmsKnowledgeRecycleService recycleService;

    @Resource
    private PmsKnowledgeLibraryMapper libraryMapper;

    @Resource
    private PmsKnowledgeDocumentMapper documentMapper;

    @Resource
    private PmsKnowledgeRecycleRecordMapper recycleRecordMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private PmsKnowledgeGroupService knowledgeGroupService;
    @MockitoBean
    private PmsKnowledgeFavoriteService favoriteService;
    @MockitoBean
    private PmsKnowledgeDocumentLikeService documentLikeService;
    @MockitoBean
    private PmsKnowledgeViewRecordService viewRecordService;
    @MockitoBean
    private PmsKnowledgeDocumentShareService documentShareService;
    @MockitoBean
    private PmsKnowledgeDocumentCommentService documentCommentService;
    @MockitoBean
    private PmsKnowledgeContentPermissionService contentPermissionService;
    @MockitoBean
    private PmsKnowledgeDocumentLabelService documentLabelService;
    @MockitoBean
    private PermissionApi permissionApi;
    @MockitoBean
    private AdminUserApi adminUserApi;
    @MockitoBean
    private PmsKnowledgeLibraryTemplateService libraryTemplateService;
    @MockitoBean
    private PmsKnowledgeLibraryMemberService memberService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testRestoreContentRecycle_writesOneAuditRow() {
        PmsKnowledgeRecycleRecordDO record = prepareRecycledDocument();
        loginUser();

        recycleService.restoreContentRecycle(record.getId(), LOGIN_USER_ID);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("PMS 知识库回收站", row.getType());
        assertEquals("恢复回收站对象", row.getSubType());
        assertEquals(record.getId(), row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains("DOCUMENT"));
        assertTrue(row.getAction().contains("测试文档"));
    }

    @Test
    public void testDeleteContentRecycle_writesOneAuditRow() {
        PmsKnowledgeRecycleRecordDO record = prepareRecycledDocument();
        loginUser();

        recycleService.deleteContentRecycle(record.getId(), LOGIN_USER_ID);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("PMS 知识库回收站", row.getType());
        assertEquals("彻底删除回收站对象", row.getSubType());
        assertEquals(record.getId(), row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains("DOCUMENT"));
        assertTrue(row.getAction().contains("测试文档"));
    }

    /**
     * 造一个已移入回收站的文档，并返回对应的回收站记录
     */
    private PmsKnowledgeRecycleRecordDO prepareRecycledDocument() {
        PmsKnowledgeLibraryDO library = randomPojo(PmsKnowledgeLibraryDO.class,
                item -> item.setId(null).setName("测试知识库").setOpenStatus(false).setStatus(1));
        libraryMapper.insert(library);
        PmsKnowledgeDocumentDO document = randomPojo(PmsKnowledgeDocumentDO.class,
                item -> item.setId(null).setLibraryId(library.getId()).setPermissionId(randomLongId())
                        .setFolderId(0L).setParentId(0L).setTitle("测试文档")
                        .setType(PmsKnowledgeDocumentTypeEnum.RICH_TEXT.getType()).setStatus(1));
        documentMapper.insert(document);
        recycleService.recycleDocument(document, Collections.singletonList(document), LOGIN_USER_ID);
        return recycleRecordMapper.selectByTypeAndEntityId(
                PmsKnowledgeObjectTypeEnum.DOCUMENT.getType(), document.getId());
    }

    private void loginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
