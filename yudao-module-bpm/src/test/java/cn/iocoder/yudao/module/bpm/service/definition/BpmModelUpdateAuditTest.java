package cn.iocoder.yudao.module.bpm.service.definition;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.bpm.controller.admin.definition.vo.model.BpmModelMetaInfoVO;
import cn.iocoder.yudao.module.bpm.controller.admin.definition.vo.model.BpmModelSaveReqVO;
import cn.iocoder.yudao.module.bpm.framework.flowable.core.candidate.BpmTaskCandidateInvoker;
import cn.iocoder.yudao.module.bpm.service.task.BpmProcessInstanceCopyService;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.repository.Model;
import org.flowable.engine.repository.ModelQuery;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * bpm 流程模型三处更新的业务审计行为测试：断言 {@code system_operate_log} 真落行，且 Flowable 的字符串编号不进 biz_id。
 *
 * Audit behaviour test for the three bpm model updates: asserts real rows in system_operate_log and
 * that Flowable's string model id never lands in biz_id.
 */
@Import({BpmModelServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class BpmModelUpdateAuditTest extends BaseDbUnitTest {

    private static final String MODEL_ID = "model-uuid-1";

    @Resource
    private BpmModelServiceImpl modelService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private RepositoryService repositoryService;
    @MockitoBean
    private BpmProcessDefinitionService processDefinitionService;
    @MockitoBean
    private BpmFormService formService;
    @MockitoBean
    private BpmTaskCandidateInvoker taskCandidateInvoker;
    @MockitoBean
    private HistoryService historyService;
    @MockitoBean
    private RuntimeService runtimeService;
    @MockitoBean
    private TaskService taskService;
    @MockitoBean
    private BpmProcessInstanceCopyService processInstanceCopyService;

    private Model model;

    @BeforeEach
    public void stubFlowableModel() {
        model = mock(Model.class);
        when(model.getId()).thenReturn(MODEL_ID);
        when(model.getName()).thenReturn("model-a");
        when(model.getKey()).thenReturn("key-a");
        when(model.getMetaInfo()).thenReturn(JsonUtils.toJsonString(
                new BpmModelMetaInfoVO().setManagerUserIds(List.of(1L))));
        when(model.getCreateTime()).thenReturn(new java.util.Date());
        when(model.getLastUpdateTime()).thenReturn(new java.util.Date());
        when(model.getVersion()).thenReturn(1);

        ModelQuery query = mock(ModelQuery.class);
        when(repositoryService.createModelQuery()).thenReturn(query);
        when(query.modelId(anyString())).thenReturn(query);
        when(query.modelTenantId(nullable(String.class))).thenReturn(query);
        when(query.singleResult()).thenReturn(model);
        when(query.list()).thenAnswer(invocation -> new ArrayList<>(List.of(model)));
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateModel_writesOneRowAnchoredOnOperator() {
        mockLoginUser();

        BpmModelSaveReqVO updateReqVO = new BpmModelSaveReqVO();
        updateReqVO.setId(MODEL_ID);
        updateReqVO.setName("model-b");
        updateReqVO.setKey("key-a");
        modelService.updateModel(1L, updateReqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> "更新流程模型".equals(row.getSubType())).collect(Collectors.toList());
        assertEquals(1, rows.size());
        assertEquals(1L, rows.get(0).getBizId(), "模型编号是 Flowable 的 UUID，biz_id 取操作人");
        assertTrue(rows.get(0).getAction().contains("model-b"),
                "action 应含模型名: " + rows.get(0).getAction());
    }

    @Test
    public void testUpdateModelSortBatch_writesOneRowAnchoredOnOperator() {
        mockLoginUser();

        modelService.updateModelSortBatch(1L, List.of(MODEL_ID));

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> "批量更新流程模型排序".equals(row.getSubType())).collect(Collectors.toList());
        assertEquals(1, rows.size());
        assertEquals(1L, rows.get(0).getBizId());
        assertTrue(rows.get(0).getAction().contains("1"),
                "action 应含数量: " + rows.get(0).getAction());
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
