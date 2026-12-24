package cn.iocoder.yudao.module.oa.service.seal;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.bpm.api.task.BpmProcessInstanceApi;
import cn.iocoder.yudao.module.bpm.api.task.dto.BpmProcessInstanceCreateReqDTO;
import cn.iocoder.yudao.module.oa.controller.admin.seal.vo.apply.OaSealApplySaveReqVO;
import cn.iocoder.yudao.module.oa.dal.dataobject.seal.OaSealApplyDO;
import cn.iocoder.yudao.module.oa.dal.dataobject.seal.OaSealDO;
import cn.iocoder.yudao.module.oa.dal.mysql.seal.OaSealApplyMapper;
import cn.iocoder.yudao.module.oa.dal.redis.no.OaNoRedisDAO;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static cn.iocoder.yudao.framework.common.util.object.BeanUtils.toBean;
import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomPojo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for the five seal-application endpoints: asserts real rows in system_operate_log.
 * 用印申请五个写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({OaSealApplyServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class OaSealApplyAuditTest extends BaseDbUnitTest {

    @Resource
    private OaSealApplyService sealApplyService;

    @Resource
    private OaSealApplyMapper sealApplyMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private OaSealService sealService;
    @MockitoBean
    private AdminUserApi adminUserApi;
    @MockitoBean
    private BpmProcessInstanceApi processInstanceApi;
    @MockitoBean
    private OaNoRedisDAO noRedisDAO;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateSealApply_writesOneAuditRow() {
        OaSealApplySaveReqVO reqVO = toBean(randomSealApplyDO(), OaSealApplySaveReqVO.class).setId(null);
        when(sealService.validateSealExists(anyLong())).thenReturn(randomSealDO());
        when(adminUserApi.getUser(1024L)).thenReturn(new AdminUserRespDTO().setId(1024L).setDeptId(20L));
        when(noRedisDAO.generate(OaNoRedisDAO.SEAL_APPLY_NO_PREFIX)).thenReturn("YY20261224000001");
        mockLoginUser();

        Long id = sealApplyService.createSealApply(reqVO, 1024L);

        OperateLogDO row = singleRow();
        assertEquals(id, row.getBizId());
        assertEquals("OA 用印申请", row.getType());
        assertEquals("创建用印申请", row.getSubType());
    }

    @Test
    public void testUpdateSealApply_writesOneAuditRow() {
        OaSealApplyDO apply = insertDraftApply();
        OaSealApplySaveReqVO reqVO = toBean(apply, OaSealApplySaveReqVO.class);
        when(sealService.validateSealExists(anyLong())).thenReturn(randomSealDO());
        mockLoginUser();

        sealApplyService.updateSealApply(reqVO, 1024L);

        assertOneRow(apply.getId(), "修改用印申请");
    }

    @Test
    public void testDeleteSealApply_writesOneAuditRow() {
        OaSealApplyDO apply = insertDraftApply();
        mockLoginUser();

        sealApplyService.deleteSealApply(apply.getId(), 1024L);

        assertOneRow(apply.getId(), "删除用印申请");
    }

    @Test
    public void testSubmitSealApply_writesOneAuditRow() {
        OaSealApplyDO apply = insertDraftApply();
        when(sealService.validateSealExists(anyLong())).thenReturn(randomSealDO());
        when(processInstanceApi.createProcessInstance(any(), any(BpmProcessInstanceCreateReqDTO.class)))
                .thenReturn("proc-1");
        mockLoginUser();

        sealApplyService.submitSealApply(apply.getId(), 1024L);

        assertOneRow(apply.getId(), "提交用印申请");
    }

    @Test
    public void testCancelSealApply_writesOneAuditRow() {
        OaSealApplyDO apply = insertDraftApply().setStatus(1).setProcessInstanceId("proc-1");
        sealApplyMapper.updateById(apply);
        mockLoginUser();

        sealApplyService.cancelSealApply(apply.getId(), 1024L);

        assertOneRow(apply.getId(), "撤销用印申请");
    }

    private OaSealApplyDO insertDraftApply() {
        OaSealApplyDO apply = randomSealApplyDO().setUserId(1024L);
        sealApplyMapper.insert(apply);
        return apply;
    }

    private void assertOneRow(Long bizId, String subType) {
        OperateLogDO row = singleRow();
        assertEquals(bizId, row.getBizId());
        assertEquals("OA 用印申请", row.getType());
        assertEquals(subType, row.getSubType());
        assertTrue(row.getAction().contains(String.valueOf(bizId)), "action 应写明申请编号: " + row.getAction());
    }

    private OperateLogDO singleRow() {
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        assertEquals(Long.valueOf(1024L), rows.get(0).getUserId());
        return rows.get(0);
    }

    private static OaSealApplyDO randomSealApplyDO() {
        return randomPojo(OaSealApplyDO.class, o -> o.setId(null).setUserId(10L).setDeptId(20L).setSealId(30L)
                .setKeeperUserId(40L).setSealType(1).setKeeperDeptId(20L).setType(1).setMode(2).setDocumentCount(1)
                .setContractPrice(BigDecimal.ONE)
                .setExpectedUseTime(LocalDateTime.now().plusDays(1).withNano(0))
                .setExpectedReturnTime(LocalDateTime.now().plusDays(1).plusHours(2).withNano(0))
                .setActualUseTime(null).setActualReturnTime(null).setStatus(-1).setUseStatus(0)
                .setProcessInstanceId(null).setFileUrls(Collections.emptyList()));
    }

    private static OaSealDO randomSealDO() {
        return randomPojo(OaSealDO.class, o -> o.setId(30L).setNo("S-30").setName("合同章").setType(1)
                .setKeeperUserId(40L).setKeeperDeptId(20L));
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
