package cn.iocoder.yudao.module.ai.service.model;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.ai.controller.admin.model.vo.apikey.AiApiKeySaveReqVO;
import cn.iocoder.yudao.module.ai.controller.admin.model.vo.model.AiModelSaveReqVO;
import cn.iocoder.yudao.module.ai.controller.admin.model.vo.tool.AiToolSaveReqVO;
import cn.iocoder.yudao.module.ai.controller.admin.workflow.vo.AiWorkflowSaveReqVO;
import cn.iocoder.yudao.module.ai.dal.dataobject.model.AiApiKeyDO;
import cn.iocoder.yudao.module.ai.dal.mysql.model.AiApiKeyMapper;
import cn.iocoder.yudao.module.ai.framework.ai.core.YudaoToolCallbackResolver;
import cn.iocoder.yudao.module.ai.framework.ai.core.model.AiModelFactory;
import cn.iocoder.yudao.module.ai.service.workflow.AiWorkflowServiceImpl;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * AI 密钥 / 工具 / 模型 / 工作流四类写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 *
 * Audit behaviour test for the ai api-key, tool, model and workflow writes:
 * asserts real rows in system_operate_log.
 */
@Import({AiApiKeyServiceImpl.class, AiToolServiceImpl.class, AiModelServiceImpl.class,
        AiWorkflowServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class AiConfigAuditTest extends BaseDbUnitTest {

    @Resource
    private AiApiKeyServiceImpl apiKeyService;
    @Resource
    private AiToolServiceImpl toolService;
    @Resource
    private AiModelServiceImpl modelService;
    @Resource
    private AiWorkflowServiceImpl workflowService;

    @Resource
    private AiApiKeyMapper apiKeyMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private YudaoToolCallbackResolver toolCallbackResolver;
    @MockitoBean
    private AiModelFactory modelFactory;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testApiKeyLifecycle_writesThreeRowsWithoutSecret() {
        mockLoginUser();

        Long id = apiKeyService.createApiKey(new AiApiKeySaveReqVO().setName("key-a")
                .setApiKey("sk-live-secret").setPlatform("OpenAI").setStatus(0));
        apiKeyService.updateApiKey(new AiApiKeySaveReqVO().setId(id).setName("key-b")
                .setApiKey("sk-live-secret-2").setPlatform("OpenAI").setStatus(0));
        apiKeyService.deleteApiKey(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(3, rows.size());
        assertEquals(Set.of("创建 API 密钥", "更新 API 密钥", "删除 API 密钥"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().allMatch(row -> "AI 密钥".equals(row.getType())));
        assertTrue(rows.stream().allMatch(row -> Long.valueOf(1024L).equals(row.getUserId())));
        assertTrue(rows.stream().noneMatch(row -> row.getAction().contains("sk-live-secret")),
                "action 不得写密钥原文");
    }

    @Test
    public void testToolLifecycle_writesThreeRows() {
        mockLoginUser();
        when(toolCallbackResolver.resolve("echo")).thenReturn(mock(ToolCallback.class));

        Long id = toolService.createTool(new AiToolSaveReqVO().setName("echo").setStatus(0));
        toolService.updateTool(new AiToolSaveReqVO().setId(id).setName("echo")
                .setDescription("回显").setStatus(0));
        toolService.deleteTool(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(3, rows.size());
        assertEquals(Set.of("创建 AI 工具", "更新 AI 工具", "删除 AI 工具"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().filter(row -> !"删除 AI 工具".equals(row.getSubType()))
                .allMatch(row -> row.getAction().contains("echo")));
    }

    @Test
    public void testModelLifecycle_writesThreeRows() {
        mockLoginUser();
        AiApiKeyDO apiKey = new AiApiKeyDO().setName("key").setApiKey("sk").setPlatform("OpenAI").setStatus(0);
        apiKeyMapper.insert(apiKey);

        Long id = modelService.createModel(new AiModelSaveReqVO().setKeyId(apiKey.getId())
                .setName("gpt").setModel("gpt-4o").setPlatform("OpenAI").setType(1).setSort(1).setStatus(0));
        modelService.updateModel(new AiModelSaveReqVO().setId(id).setKeyId(apiKey.getId())
                .setName("gpt-2").setModel("gpt-4o-mini").setPlatform("OpenAI").setType(1).setSort(1).setStatus(0));
        modelService.deleteModel(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(3, rows.size());
        assertEquals(Set.of("创建 AI 模型", "更新 AI 模型", "删除 AI 模型"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("gpt-4o-mini")));
    }

    @Test
    public void testWorkflowLifecycle_writesThreeRows() {
        mockLoginUser();

        Long id = workflowService.createWorkflow(new AiWorkflowSaveReqVO().setCode("wf-a")
                .setName("流程 A").setGraph("{}").setStatus(0));
        workflowService.updateWorkflow(new AiWorkflowSaveReqVO().setId(id).setCode("wf-a")
                .setName("流程 B").setGraph("{}").setStatus(0));
        workflowService.deleteWorkflow(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(3, rows.size());
        assertEquals(Set.of("创建 AI 工作流", "更新 AI 工作流", "删除 AI 工作流"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("wf-a")));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("流程 B")));
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
