package cn.iocoder.yudao.module.ai1.service.knowledge;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.ai1.controller.admin.knowledge.vo.base.Ai1KnowledgeBaseSaveReqVO;
import cn.iocoder.yudao.module.ai1.controller.admin.knowledge.vo.document.Ai1KnowledgeDocumentSaveReqVO;
import cn.iocoder.yudao.module.ai1.harness.rag.Ai1RagTool;
import cn.iocoder.yudao.module.ai1.harness.skill.Ai1SkillToolFactory;
import cn.iocoder.yudao.module.ai1.service.agent.Ai1AgentServiceImpl;
import cn.iocoder.yudao.module.ai1.service.model.Ai1ModelService;
import cn.iocoder.yudao.module.ai1.service.model.bo.Ai1ModelRespBO;
import cn.iocoder.yudao.module.ai1.service.session.Ai1SessionService;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

/**
 * ai1 知识库与知识文档十一条写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 *
 * Audit behaviour test for the eleven ai1 knowledge-base and knowledge-document writes:
 * asserts real rows in system_operate_log.
 */
@Import({Ai1KnowledgeBaseServiceImpl.class, Ai1KnowledgeDocumentServiceImpl.class,
        Ai1AgentServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class Ai1KnowledgeAuditTest extends BaseDbUnitTest {

    /** 嵌入模型供应商标识；其余供应商按对话模型处理 */
    private static final Long EMBEDDING_PROVIDER_ID = 12L;

    @Resource
    private Ai1KnowledgeBaseServiceImpl knowledgeBaseService;
    @Resource
    private Ai1KnowledgeDocumentServiceImpl knowledgeDocumentService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private Ai1ModelService modelService;
    @MockitoBean
    private Ai1RagTool ragTool;
    @MockitoBean
    private Ai1SessionService sessionService;
    @MockitoBean
    private Ai1SkillToolFactory skillToolFactory;

    @BeforeEach
    public void stubModelAndVectorizer() {
        lenient().when(modelService.getModelRespBO(any(), any())).thenAnswer(invocation -> {
            Ai1ModelRespBO model = new Ai1ModelRespBO();
            Long providerId = invocation.getArgument(0);
            model.setModelType(EMBEDDING_PROVIDER_ID.equals(providerId) ? 1 : 0);
            return model;
        });
        lenient().when(ragTool.vectorize(any(), any(), any())).thenReturn(3);
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testKnowledgeBaseLifecycle_writesThreeRows() {
        mockLoginUser();

        Long id = knowledgeBaseService.createKnowledgeBase(knowledgeBase("kb-a"));
        knowledgeBaseService.updateKnowledgeBase(knowledgeBase("kb-b").setId(id));
        knowledgeBaseService.deleteKnowledgeBase(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(3, rows.size());
        assertEquals(Set.of("创建知识库", "更新知识库", "删除知识库"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("kb-b")));
        assertNull(knowledgeBaseService.getKnowledgeBase(id));
    }

    @Test
    public void testKnowledgeBaseDeleteList_writesOneBatchRow() {
        mockLoginUser();
        Long id1 = knowledgeBaseService.createKnowledgeBase(knowledgeBase("kb1"));
        Long id2 = knowledgeBaseService.createKnowledgeBase(knowledgeBase("kb2"));

        knowledgeBaseService.deleteKnowledgeBaseListByIds(List.of(id1, id2));

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> "批量删除知识库".equals(row.getSubType())).toList();
        assertEquals(1, rows.size());
        assertEquals(id1, rows.get(0).getBizId());
        assertTrue(rows.get(0).getAction().contains("2"), "action 应含数量: " + rows.get(0).getAction());
        assertNull(knowledgeBaseService.getKnowledgeBase(id1));
        assertNull(knowledgeBaseService.getKnowledgeBase(id2));
    }

    @Test
    public void testKnowledgeDocumentLifecycle_writesThreeRows() {
        mockLoginUser();
        Long kbId = knowledgeBaseService.createKnowledgeBase(knowledgeBase("kb"));

        Long id = knowledgeDocumentService.createKnowledgeDocument(document(kbId, "doc-a"));
        knowledgeDocumentService.updateKnowledgeDocument(document(kbId, "doc-b").setId(id));
        knowledgeDocumentService.deleteKnowledgeDocument(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> Set.of("创建知识文档", "更新知识文档", "删除知识文档")
                        .contains(row.getSubType())).toList();
        assertEquals(3, rows.size());
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("doc-b")));
        assertNull(knowledgeDocumentService.getKnowledgeDocument(id));
    }

    @Test
    public void testKnowledgeDocumentUpload_writesOneRowWithFileId() {
        mockLoginUser();
        Long kbId = knowledgeBaseService.createKnowledgeBase(knowledgeBase("kb"));

        MockMultipartFile file = new MockMultipartFile("file", "notes.md", "text/markdown",
                "hello knowledge".getBytes(StandardCharsets.UTF_8));
        Long docId = knowledgeDocumentService.uploadKnowledgeDocument(kbId, file);

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> "上传知识文档".equals(row.getSubType())).toList();
        assertEquals(1, rows.size());
        assertEquals(docId, rows.get(0).getBizId());
        assertTrue(rows.get(0).getAction().contains("notes.md"),
                "action 应含文件名: " + rows.get(0).getAction());
    }

    @Test
    public void testKnowledgeDocumentDeleteList_writesOneBatchRow() {
        mockLoginUser();
        Long kbId = knowledgeBaseService.createKnowledgeBase(knowledgeBase("kb"));
        Long id1 = knowledgeDocumentService.createKnowledgeDocument(document(kbId, "d1"));
        Long id2 = knowledgeDocumentService.createKnowledgeDocument(document(kbId, "d2"));

        knowledgeDocumentService.deleteKnowledgeDocumentListByIds(List.of(id1, id2));

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> "批量删除知识文档".equals(row.getSubType())).toList();
        assertEquals(1, rows.size());
        assertEquals(id1, rows.get(0).getBizId());
        assertTrue(rows.get(0).getAction().contains("2"), "action 应含数量: " + rows.get(0).getAction());
    }

    @Test
    public void testVectorizeOneDocument_writesOneRowWithChunkCount() {
        mockLoginUser();
        Long kbId = knowledgeBaseService.createKnowledgeBase(knowledgeBase("kb"));
        Long id = knowledgeDocumentService.createKnowledgeDocument(document(kbId, "doc"));

        Integer chunks = knowledgeDocumentService.vectorizeKnowledgeDocument(id);

        assertEquals(3, chunks);
        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> "向量化知识文档".equals(row.getSubType())).toList();
        assertEquals(1, rows.size());
        assertEquals(id, rows.get(0).getBizId());
        assertTrue(rows.get(0).getAction().contains("3"), "action 应含分片数: " + rows.get(0).getAction());
    }

    @Test
    public void testVectorizeAllDocuments_writesOneRowAnchoredOnKnowledgeBase() {
        mockLoginUser();
        Long kbId = knowledgeBaseService.createKnowledgeBase(knowledgeBase("kb"));
        knowledgeDocumentService.createKnowledgeDocument(document(kbId, "d1"));
        knowledgeDocumentService.createKnowledgeDocument(document(kbId, "d2"));

        knowledgeDocumentService.vectorizeKnowledgeDocumentListByKnowledgeBaseId(kbId);

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> "批量向量化知识文档".equals(row.getSubType())).toList();
        assertEquals(1, rows.size());
        assertEquals(kbId, rows.get(0).getBizId());
        assertTrue(rows.get(0).getAction().contains("成功 2"),
                "action 应含成功篇数: " + rows.get(0).getAction());
    }

    private static Ai1KnowledgeBaseSaveReqVO knowledgeBase(String name) {
        return new Ai1KnowledgeBaseSaveReqVO().setName(name)
                .setEmbeddingProviderId(EMBEDDING_PROVIDER_ID).setEmbeddingModelId(21L);
    }

    private static Ai1KnowledgeDocumentSaveReqVO document(Long knowledgeBaseId, String name) {
        return new Ai1KnowledgeDocumentSaveReqVO().setKnowledgeBaseId(knowledgeBaseId)
                .setName(name).setContent("content of " + name);
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
