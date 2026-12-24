package cn.iocoder.yudao.module.ai.service.knowledge;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.ai.controller.admin.knowledge.vo.document.AiKnowledgeDocumentCreateListReqVO;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tokenizer.TokenCountEstimator;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

/**
 * 批量创建知识文档的业务审计行为测试：断言 {@code system_operate_log} 真落一行，且 biz_id 指向新文档。
 *
 * Audit behaviour test for the batch knowledge-document creation: asserts one real row in
 * system_operate_log whose biz_id anchors on the newly inserted document.
 */
@Import({AiKnowledgeDocumentServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class AiKnowledgeDocumentAuditTest extends BaseDbUnitTest {

    private static final Long KNOWLEDGE_ID = 9L;

    @MockitoSpyBean
    private AiKnowledgeDocumentServiceImpl documentService;

    @MockitoBean
    private AiKnowledgeService knowledgeService;
    @MockitoBean
    private AiKnowledgeSegmentService knowledgeSegmentService;
    @MockitoBean
    private TokenCountEstimator tokenCountEstimator;

    @Resource
    private OperateLogMapper operateLogMapper;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateDocumentList_anchorsAuditOnNewDocument() {
        mockLoginUser();
        // 跳过真实下载：切片器与文档服务都是 mock，只有 readUrl 走本地桩
        doReturn("knowledge content").when(documentService).readUrl(anyString());
        when(tokenCountEstimator.estimate(anyString())).thenReturn(3);

        List<Long> ids = documentService.createKnowledgeDocumentList(
                new AiKnowledgeDocumentCreateListReqVO().setKnowledgeId(KNOWLEDGE_ID).setSegmentMaxTokens(200)
                        .setList(List.of(document("doc-a"), document("doc-b"))));

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("批量创建知识库文档", row.getSubType());
        assertEquals("AI 知识库文档", row.getType());
        assertEquals(ids.get(0), row.getBizId(), "biz_id 应指向新插入的首篇文档，而不是知识库");
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(KNOWLEDGE_ID)),
                "action 应点名知识库: " + row.getAction());
        assertFalse(row.getAction().contains("knowledge content"), "action 不应包含文档正文: " + row.getAction());
    }

    private static AiKnowledgeDocumentCreateListReqVO.Document document(String name) {
        return new AiKnowledgeDocumentCreateListReqVO.Document().setName(name).setUrl("https://example.com/" + name);
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
