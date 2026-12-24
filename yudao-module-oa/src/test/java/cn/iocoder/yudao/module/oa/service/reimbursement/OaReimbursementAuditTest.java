package cn.iocoder.yudao.module.oa.service.reimbursement;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.jackson.config.YudaoJacksonAutoConfiguration;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.bpm.api.task.BpmProcessInstanceApi;
import cn.iocoder.yudao.module.bpm.api.task.dto.BpmProcessInstanceCreateReqDTO;
import cn.iocoder.yudao.module.oa.controller.admin.reimbursement.vo.OaReimbursementSaveReqVO;
import cn.iocoder.yudao.module.oa.controller.admin.reimbursement.vo.OaReimbursementSubmitReqVO;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import com.baomidou.mybatisplus.extension.handlers.Jackson3TypeHandler;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for the three reimbursement endpoints: asserts real rows in system_operate_log.
 * 报销申请三个写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({OaReimbursementServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class, JacksonAutoConfiguration.class, YudaoJacksonAutoConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaReimbursementAuditTest extends BaseDbUnitTest {

    @Resource
    private OaReimbursementService reimbursementService;

    @Resource
    private OperateLogMapper operateLogMapper;
    @Resource
    private ObjectMapper objectMapper;

    @MockitoBean
    private AdminUserApi adminUserApi;
    @MockitoBean
    private BpmProcessInstanceApi processInstanceApi;

    @BeforeEach
    public void before() {
        // 明细以 JSON 落库，静态共享的处理器需要当前上下文的 mapper
        Jackson3TypeHandler.setObjectMapper(objectMapper);
        mockLoginUser();
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateReimbursement_writesOneAuditRow() {
        Long id = reimbursementService.createReimbursement(newSaveReqVO());

        OperateLogDO row = singleRow("创建报销申请");
        assertEquals(id, row.getBizId());
        assertEquals("OA 报销申请", row.getType());
        assertTrue(row.getAction().contains("差旅报销单"), "action 应写明标题: " + row.getAction());
        assertTrue(row.getAction().contains("10"), "action 应写明金额: " + row.getAction());
    }

    @Test
    public void testUpdateReimbursement_writesOneAuditRow() {
        Long id = reimbursementService.createReimbursement(newSaveReqVO());
        OaReimbursementSaveReqVO reqVO = newSaveReqVO().setId(id).setTitle("差旅报销单-改");

        reimbursementService.updateReimbursement(reqVO, 1024L);

        OperateLogDO row = singleRow("修改报销申请");
        assertEquals(id, row.getBizId());
        assertTrue(row.getAction().contains("差旅报销单-改"), "action 应写明新标题: " + row.getAction());
    }

    @Test
    public void testSubmitReimbursement_writesOneAuditRow() {
        Long id = reimbursementService.createReimbursement(newSaveReqVO());
        when(processInstanceApi.createProcessInstance(any(), any(BpmProcessInstanceCreateReqDTO.class)))
                .thenReturn("proc-1");

        reimbursementService.submitReimbursement(new OaReimbursementSubmitReqVO().setId(id), 1024L);

        OperateLogDO row = singleRow("提交报销申请");
        assertEquals(id, row.getBizId());
    }

    private static OaReimbursementSaveReqVO newSaveReqVO() {
        OaReimbursementSaveReqVO.Item item = new OaReimbursementSaveReqVO.Item()
                .setExpenseTime(LocalDateTime.now().withNano(0))
                .setExpenseType(1)
                .setDescription("高铁票")
                .setInvoiceCount(2)
                .setPrice(BigDecimal.TEN);
        return new OaReimbursementSaveReqVO()
                .setTitle("差旅报销单")
                .setUrgency(1)
                .setWitnessUserId(40L)
                .setPaymentMethod(1)
                .setItems(List.of(item));
    }

    private OperateLogDO singleRow(String subType) {
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        OperateLogDO matched = rows.stream().filter(row -> subType.equals(row.getSubType())).findFirst().orElse(null);
        assertEquals(1, rows.stream().filter(row -> subType.equals(row.getSubType())).count(),
                "应恰好一行 " + subType);
        assertEquals(Long.valueOf(1024L), matched.getUserId());
        return matched;
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
