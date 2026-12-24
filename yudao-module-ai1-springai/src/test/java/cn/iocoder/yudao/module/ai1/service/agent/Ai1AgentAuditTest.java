package cn.iocoder.yudao.module.ai1.service.agent;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.ai1.controller.admin.agent.vo.Ai1AgentSaveReqVO;
import cn.iocoder.yudao.module.ai1.harness.skill.Ai1SkillToolFactory;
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
 * ai1 智能体五条写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 *
 * Audit behaviour test for the five ai1 agent writes: asserts real rows in system_operate_log.
 */
@Import({Ai1AgentServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class Ai1AgentAuditTest extends BaseDbUnitTest {

    @Resource
    private Ai1AgentServiceImpl agentService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private Ai1ModelService modelService;
    @MockitoBean
    private Ai1SessionService sessionService;
    @MockitoBean
    private Ai1SkillToolFactory skillToolFactory;

    @BeforeEach
    public void stubChatModel() {
        lenient().when(modelService.getModelRespBO(any(), any())).thenReturn(chatModel());
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testAgentLifecycle_writesFourRows() {
        mockLoginUser();

        Long id = agentService.createAgent(new Ai1AgentSaveReqVO().setName("agent-a")
                .setProviderId(1L).setModelId(2L));
        agentService.updateAgent(new Ai1AgentSaveReqVO().setId(id).setName("agent-b")
                .setProviderId(1L).setModelId(2L));
        agentService.updateAgentStatus(id, 0);
        agentService.deleteAgent(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(4, rows.size());
        assertEquals(Set.of("创建智能体", "更新智能体", "更新智能体状态", "删除智能体"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("agent-b")));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("从 1 改为 0")),
                "状态变更应能读出旧值与新值（新建默认禁用 1，此处启用为 0）: " + rows);
        assertNull(agentService.getAgent(id));
    }

    @Test
    public void testAgentDeleteList_writesOneBatchRow() {
        mockLoginUser();
        Long id1 = agentService.createAgent(new Ai1AgentSaveReqVO().setName("a1")
                .setProviderId(1L).setModelId(2L));
        Long id2 = agentService.createAgent(new Ai1AgentSaveReqVO().setName("a2")
                .setProviderId(1L).setModelId(2L));

        agentService.deleteAgentListByIds(List.of(id1, id2));

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> "批量删除智能体".equals(row.getSubType())).toList();
        assertEquals(1, rows.size());
        assertEquals(id1, rows.get(0).getBizId());
        assertTrue(rows.get(0).getAction().contains("2"), "action 应含数量: " + rows.get(0).getAction());
        assertNull(agentService.getAgent(id1));
        assertNull(agentService.getAgent(id2));
    }

    private static Ai1ModelRespBO chatModel() {
        Ai1ModelRespBO model = new Ai1ModelRespBO();
        model.setModelType(0);
        return model;
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
