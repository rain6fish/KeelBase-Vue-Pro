package cn.iocoder.yudao.module.ai1.service.model;

import cn.com.keelbase.runtime.audit.AuditService;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.ai1.controller.admin.mcp.vo.Ai1McpSaveReqVO;
import cn.iocoder.yudao.module.ai1.controller.admin.model.vo.model.Ai1ModelImportReqVO;
import cn.iocoder.yudao.module.ai1.controller.admin.model.vo.model.Ai1ModelSaveReqVO;
import cn.iocoder.yudao.module.ai1.controller.admin.model.vo.provider.Ai1ProviderSaveReqVO;
import cn.iocoder.yudao.module.ai1.controller.admin.skill.vo.skill.Ai1SkillSaveReqVO;
import cn.iocoder.yudao.module.ai1.harness.llm.Ai1LlmModelFactory;
import cn.iocoder.yudao.module.ai1.harness.mcp.Ai1McpClientTool;
import cn.iocoder.yudao.module.ai1.harness.model.Ai1ProviderTool;
import cn.iocoder.yudao.module.ai1.service.agent.Ai1AgentService;
import cn.iocoder.yudao.module.ai1.service.knowledge.Ai1KnowledgeBaseService;
import cn.iocoder.yudao.module.ai1.service.mcp.Ai1McpServiceImpl;
import cn.iocoder.yudao.module.ai1.service.skill.Ai1SkillFileService;
import cn.iocoder.yudao.module.ai1.service.skill.Ai1SkillServiceImpl;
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
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

/**
 * AI1 供应商 / MCP / 技能 / 模型四类写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 *
 * Audit behaviour test for the ai1 provider, mcp, skill and model writes:
 * asserts real rows in system_operate_log.
 */
@Import({Ai1ProviderServiceImpl.class, Ai1ModelServiceImpl.class, Ai1McpServiceImpl.class,
        Ai1SkillServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class Ai1ConfigAuditTest extends BaseDbUnitTest {

    @Resource
    private Ai1ProviderServiceImpl providerService;
    @Resource
    private Ai1ModelServiceImpl modelService;
    @Resource
    private Ai1McpServiceImpl mcpService;
    @Resource
    private Ai1SkillServiceImpl skillService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private Ai1LlmModelFactory llmModelFactory;
    @MockitoBean
    private Ai1ProviderTool providerTool;
    @MockitoBean
    private Ai1McpClientTool mcpClientTool;
    @MockitoBean
    private AuditService auditService;
    @MockitoBean
    private Ai1SkillFileService skillFileService;
    @MockitoBean
    private Ai1AgentService agentService;
    @MockitoBean
    private Ai1KnowledgeBaseService knowledgeBaseService;

    @BeforeEach
    public void stubBindingCounts() {
        // 删除校验里的“仍被引用”计数按 0 处理；非删除用例不触发，故用 lenient
        lenient().when(agentService.getAgentCountBySkillIds(any())).thenReturn(0L);
        lenient().when(agentService.getAgentCountByModelIds(any())).thenReturn(0L);
        lenient().when(knowledgeBaseService.getKnowledgeBaseCountByEmbeddingModelIds(any())).thenReturn(0L);
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testProviderLifecycle_writesThreeRowsWithoutSecret() {
        mockLoginUser();

        Long id = providerService.createProvider(new Ai1ProviderSaveReqVO().setName("p-a")
                .setBaseUrl("http://ai.local").setApiKey("sk-live-secret").setStatus(0));
        providerService.updateProvider(new Ai1ProviderSaveReqVO().setId(id).setName("p-b")
                .setBaseUrl("http://ai.local").setApiKey("sk-new-secret").setStatus(0));
        providerService.deleteProvider(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(3, rows.size());
        assertEquals(Set.of("创建 AI1 供应商", "更新 AI1 供应商", "删除 AI1 供应商"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().noneMatch(row -> row.getAction().contains("sk-live-secret")),
                "action 不得写密钥原文");
        assertTrue(rows.stream().noneMatch(row -> row.getAction().contains("sk-new-secret")),
                "action 不得写密钥原文");
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("已重新设置")));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("p-b")));
    }

    @Test
    public void testMcpLifecycle_writesThreeRows() {
        mockLoginUser();

        Long id = mcpService.createMcp(new Ai1McpSaveReqVO().setName("mcp-a").setTransport("http")
                .setUrl("http://mcp.local").setStatus(0));
        mcpService.updateMcp(new Ai1McpSaveReqVO().setId(id).setName("mcp-b").setTransport("http")
                .setUrl("http://mcp.local").setStatus(0));
        mcpService.deleteMcp(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(3, rows.size());
        assertEquals(Set.of("创建 MCP 连接", "更新 MCP 连接", "删除 MCP 连接"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("mcp-b")));
    }

    @Test
    public void testSkillLifecycle_writesThreeRows() {
        mockLoginUser();

        Long id = skillService.createSkill(new Ai1SkillSaveReqVO().setName("skill-a")
                .setVersion("1.0").setStatus(0));
        skillService.updateSkill(new Ai1SkillSaveReqVO().setId(id).setName("skill-b")
                .setVersion("1.0").setStatus(0));
        skillService.deleteSkill(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(3, rows.size());
        assertEquals(Set.of("创建 AI 技能", "更新 AI 技能", "删除 AI 技能"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("skill-b")));
    }

    @Test
    public void testModelLifecycle_writesThreeRows() {
        mockLoginUser();
        Long providerId = providerService.createProvider(new Ai1ProviderSaveReqVO().setName("provider")
                .setBaseUrl("http://ai.local").setApiKey("sk").setStatus(0));

        Long id = modelService.createModel(new Ai1ModelSaveReqVO().setProviderId(providerId)
                .setName("m-a").setModel("gpt-4o").setType(1).setStatus(0));
        modelService.updateModel(new Ai1ModelSaveReqVO().setId(id).setProviderId(providerId)
                .setName("m-b").setModel("gpt-4o-mini").setType(1).setStatus(0));
        modelService.deleteModel(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(4, rows.size(), "供应商创建也各落一行");
        List<OperateLogDO> modelRows = rows.stream()
                .filter(row -> id.equals(row.getBizId())).collect(Collectors.toList());
        assertEquals(3, modelRows.size());
        assertEquals(Set.of("创建 AI1 模型", "更新 AI1 模型", "删除 AI1 模型"),
                modelRows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(modelRows.stream().anyMatch(row -> row.getAction().contains("gpt-4o-mini")));
    }

    @Test
    public void testProviderDeleteList_writesOneBatchRow() {
        mockLoginUser();
        Long id1 = providerService.createProvider(new Ai1ProviderSaveReqVO().setName("p1")
                .setBaseUrl("http://ai.local").setApiKey("k").setStatus(0));
        Long id2 = providerService.createProvider(new Ai1ProviderSaveReqVO().setName("p2")
                .setBaseUrl("http://ai.local").setApiKey("k").setStatus(0));

        providerService.deleteProviderListByIds(List.of(id1, id2));

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> "批量删除 AI1 供应商".equals(row.getSubType())).toList();
        assertEquals(1, rows.size());
        assertEquals(id1, rows.get(0).getBizId());
        assertTrue(rows.get(0).getAction().contains("2"), "action 应含数量: " + rows.get(0).getAction());
        assertNull(providerService.getProvider(id1));
        assertNull(providerService.getProvider(id2));
    }

    @Test
    public void testMcpDeleteList_writesOneBatchRow() {
        mockLoginUser();
        Long id1 = mcpService.createMcp(new Ai1McpSaveReqVO().setName("m1").setTransport("http")
                .setUrl("http://mcp.local").setStatus(0));
        Long id2 = mcpService.createMcp(new Ai1McpSaveReqVO().setName("m2").setTransport("http")
                .setUrl("http://mcp.local").setStatus(0));

        mcpService.deleteMcpListByIds(List.of(id1, id2));

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> "批量删除 MCP 连接".equals(row.getSubType())).toList();
        assertEquals(1, rows.size());
        assertEquals(id1, rows.get(0).getBizId());
        assertTrue(rows.get(0).getAction().contains("2"), "action 应含数量: " + rows.get(0).getAction());
        assertNull(mcpService.getMcp(id1));
        assertNull(mcpService.getMcp(id2));
    }

    @Test
    public void testSkillDeleteList_writesOneBatchRow() {
        mockLoginUser();
        Long id1 = skillService.createSkill(new Ai1SkillSaveReqVO().setName("s1").setVersion("1.0").setStatus(0));
        Long id2 = skillService.createSkill(new Ai1SkillSaveReqVO().setName("s2").setVersion("1.0").setStatus(0));

        skillService.deleteSkillListByIds(List.of(id1, id2));

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> "批量删除 AI 技能".equals(row.getSubType())).toList();
        assertEquals(1, rows.size());
        assertEquals(id1, rows.get(0).getBizId());
        assertTrue(rows.get(0).getAction().contains("2"), "action 应含数量: " + rows.get(0).getAction());
        assertNull(skillService.getSkill(id1));
        assertNull(skillService.getSkill(id2));
    }

    @Test
    public void testModelDeleteList_writesOneBatchRow() {
        mockLoginUser();
        Long providerId = providerService.createProvider(new Ai1ProviderSaveReqVO().setName("provider")
                .setBaseUrl("http://ai.local").setApiKey("k").setStatus(0));
        Long id1 = modelService.createModel(new Ai1ModelSaveReqVO().setProviderId(providerId)
                .setName("m1").setModel("gpt-4o").setType(1).setStatus(0));
        Long id2 = modelService.createModel(new Ai1ModelSaveReqVO().setProviderId(providerId)
                .setName("m2").setModel("gpt-4o-mini").setType(1).setStatus(0));

        modelService.deleteModelListByIds(List.of(id1, id2));

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> "批量删除 AI1 模型".equals(row.getSubType())).toList();
        assertEquals(1, rows.size());
        assertEquals(id1, rows.get(0).getBizId());
        assertTrue(rows.get(0).getAction().contains("2"), "action 应含数量: " + rows.get(0).getAction());
        assertNull(modelService.getModel(id1));
        assertNull(modelService.getModel(id2));
    }

    @Test
    public void testModelImport_writesOneRowAnchoredOnProvider() {
        mockLoginUser();
        Long providerId = providerService.createProvider(new Ai1ProviderSaveReqVO().setName("provider")
                .setBaseUrl("http://ai.local").setApiKey("k").setStatus(0));

        Integer imported = modelService.importRemoteModelList(new Ai1ModelImportReqVO()
                .setProviderId(providerId).setModels(List.of("gpt-4o", "gpt-4o-mini")));

        assertEquals(2, imported);
        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> "导入 AI1 模型".equals(row.getSubType())).toList();
        assertEquals(1, rows.size());
        assertEquals(providerId, rows.get(0).getBizId(), "批量导入没有单一新 id，biz_id 取供应商编号");
        assertTrue(rows.get(0).getAction().contains("2"),
                "action 应含导入条数: " + rows.get(0).getAction());
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
