package cn.iocoder.yudao.module.pms.service.kb.library;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.pms.controller.admin.kb.library.vo.template.PmsKnowledgeLibraryTemplateSaveReqVO;
import cn.iocoder.yudao.module.pms.dal.dataobject.kb.library.PmsKnowledgeLibraryTemplateDO;
import cn.iocoder.yudao.module.pms.dal.mysql.kb.library.PmsKnowledgeLibraryTemplateMapper;
import cn.iocoder.yudao.module.pms.service.kb.content.PmsKnowledgeDocumentService;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PMS library-template update audit behaviour test: reads the actual row in {@code system_operate_log},
 * proving {@code @LogRecord} persists with the template id as biz_id and the document count in action.
 *
 * PMS 知识库模板更新端点的业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明 {@code @LogRecord} 真的落库，biz_id 指向模板、action 含模板名称与文档篇数。
 */
@Import({PmsKnowledgeLibraryTemplateServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class PmsKnowledgeLibraryTemplateAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private PmsKnowledgeLibraryTemplateService libraryTemplateService;

    @Resource
    private PmsKnowledgeLibraryTemplateMapper libraryTemplateMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private PmsKnowledgeDocumentService documentService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateLibraryTemplate_writesOneAuditRow() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
        // 准备已存在的模板
        PmsKnowledgeLibraryTemplateDO template = new PmsKnowledgeLibraryTemplateDO().setName("旧模板")
                .setStatus(CommonStatusEnum.ENABLE.getStatus()).setSort(0)
                .setDocuments(List.of(new PmsKnowledgeLibraryTemplateDO.Document()
                        .setTitle("旧文档").setContent("旧内容")));
        libraryTemplateMapper.insert(template);

        libraryTemplateService.updateLibraryTemplate(new PmsKnowledgeLibraryTemplateSaveReqVO()
                .setId(template.getId()).setName("审计模板").setStatus(CommonStatusEnum.ENABLE.getStatus()).setSort(0)
                .setDocuments(List.of(new PmsKnowledgeLibraryTemplateSaveReqVO.Document()
                        .setTitle("需求文档").setContent("正文"), new PmsKnowledgeLibraryTemplateSaveReqVO.Document()
                        .setTitle("设计文档").setContent("正文"))));

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("PMS 知识库模板", row.getType());
        assertEquals("更新知识库模板", row.getSubType());
        assertEquals(template.getId(), row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains("审计模板"));
        assertTrue(row.getAction().contains("含文档 2 篇"));
    }

}
