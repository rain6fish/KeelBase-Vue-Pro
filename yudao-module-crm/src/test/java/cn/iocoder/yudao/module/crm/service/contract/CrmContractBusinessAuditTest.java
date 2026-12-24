package cn.iocoder.yudao.module.crm.service.contract;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.bpm.api.task.BpmProcessInstanceApi;
import cn.iocoder.yudao.module.crm.controller.admin.business.vo.business.CrmBusinessSaveReqVO;
import cn.iocoder.yudao.module.crm.controller.admin.contract.vo.contract.CrmContractSaveReqVO;
import cn.iocoder.yudao.module.crm.dal.dataobject.business.CrmBusinessDO;
import cn.iocoder.yudao.module.crm.dal.dataobject.contract.CrmContractDO;
import cn.iocoder.yudao.module.crm.dal.mysql.business.CrmBusinessMapper;
import cn.iocoder.yudao.module.crm.dal.mysql.business.CrmBusinessProductMapper;
import cn.iocoder.yudao.module.crm.dal.mysql.contract.CrmContractMapper;
import cn.iocoder.yudao.module.crm.dal.mysql.contract.CrmContractProductMapper;
import cn.iocoder.yudao.module.crm.dal.redis.no.CrmNoRedisDAO;
import cn.iocoder.yudao.module.crm.enums.common.CrmAuditStatusEnum;
import cn.iocoder.yudao.module.crm.service.business.CrmBusinessService;
import cn.iocoder.yudao.module.crm.service.business.CrmBusinessServiceImpl;
import cn.iocoder.yudao.module.crm.service.business.CrmBusinessStatusService;
import cn.iocoder.yudao.module.crm.service.contact.CrmContactBusinessService;
import cn.iocoder.yudao.module.crm.service.contact.CrmContactService;
import cn.iocoder.yudao.module.crm.service.contract.CrmContractConfigService;
import cn.iocoder.yudao.module.crm.service.customer.CrmCustomerService;
import cn.iocoder.yudao.module.crm.service.permission.CrmPermissionService;
import cn.iocoder.yudao.module.crm.service.product.CrmProductService;
import cn.iocoder.yudao.module.crm.service.receivable.CrmReceivableService;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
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

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for the contract and business update endpoints: the action must carry the
 * product count and must never enumerate product items.
 * 合同、商机两个更新接口的审计行为测试：action 只记产品项数量，不铺开产品明细。
 */
@Import({CrmContractServiceImpl.class, CrmBusinessServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class CrmContractBusinessAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private CrmContractService contractService;
    @Resource
    private CrmBusinessService businessService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private CrmContractMapper contractMapper;
    @MockitoBean
    private CrmContractProductMapper contractProductMapper;
    @MockitoBean
    private CrmBusinessMapper businessMapper;
    @MockitoBean
    private CrmBusinessProductMapper businessProductMapper;
    @MockitoBean
    private CrmBusinessStatusService businessStatusService;
    @MockitoBean
    private CrmNoRedisDAO noRedisDAO;
    @MockitoBean
    private CrmProductService productService;
    @MockitoBean
    private CrmCustomerService customerService;
    @MockitoBean
    private CrmContactService contactService;
    @MockitoBean
    private CrmContactBusinessService contactBusinessService;
    @MockitoBean
    private CrmPermissionService permissionService;
    @MockitoBean
    private CrmContractConfigService contractConfigService;
    @MockitoBean
    private CrmReceivableService receivableService;
    @MockitoBean
    private AdminUserApi adminUserApi;
    @MockitoBean
    private BpmProcessInstanceApi bpmProcessInstanceApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateContract_recordsProductCountOnly() {
        mockLoginUser();
        CrmContractDO contract = new CrmContractDO().setId(1001L).setName("合同 A")
                .setOwnerUserId(LOGIN_USER_ID).setAuditStatus(CrmAuditStatusEnum.DRAFT.getStatus())
                .setDiscountPercent(BigDecimal.ZERO);
        when(contractMapper.selectById(1001L)).thenReturn(contract);
        when(contractProductMapper.selectListByContractId(1001L)).thenReturn(Collections.emptyList());

        CrmContractSaveReqVO reqVO = new CrmContractSaveReqVO().setId(1001L).setName("合同 A")
                .setDiscountPercent(BigDecimal.ZERO);
        reqVO.setProducts(List.of(
                new CrmContractSaveReqVO.Product(11L, new BigDecimal("100"), new BigDecimal("90"), 2),
                new CrmContractSaveReqVO.Product(12L, new BigDecimal("50"), new BigDecimal("45"), 3)));

        contractService.updateContract(reqVO);

        OperateLogDO row = singleRow();
        assertEquals(Long.valueOf(1001L), row.getBizId());
        assertEquals("CRM 合同", row.getType());
        assertTrue(row.getAction().contains("产品项【2】条"), "action 应写明产品项数量: " + row.getAction());
        assertFalse(row.getAction().contains("productId"), "action 不得铺开产品明细: " + row.getAction());
    }

    @Test
    public void testUpdateBusiness_recordsProductCountOnly() {
        mockLoginUser();
        CrmBusinessDO business = new CrmBusinessDO().setId(2001L).setName("商机 A")
                .setOwnerUserId(LOGIN_USER_ID).setDiscountPercent(BigDecimal.ZERO);
        when(businessMapper.selectById(2001L)).thenReturn(business);
        when(businessProductMapper.selectListByBusinessId(2001L)).thenReturn(Collections.emptyList());

        CrmBusinessSaveReqVO reqVO = new CrmBusinessSaveReqVO().setId(2001L).setName("商机 A")
                .setDiscountPercent(BigDecimal.ZERO);
        reqVO.setProducts(List.of(
                new CrmBusinessSaveReqVO.BusinessProduct(21L, new BigDecimal("100"), new BigDecimal("90"), 1),
                new CrmBusinessSaveReqVO.BusinessProduct(22L, new BigDecimal("200"), new BigDecimal("180"), 4),
                new CrmBusinessSaveReqVO.BusinessProduct(23L, new BigDecimal("300"), new BigDecimal("270"), 5)));

        businessService.updateBusiness(reqVO);

        OperateLogDO row = singleRow();
        assertEquals(Long.valueOf(2001L), row.getBizId());
        assertEquals("CRM 商机", row.getType());
        assertTrue(row.getAction().contains("产品项【3】条"), "action 应写明产品项数量: " + row.getAction());
        assertFalse(row.getAction().contains("productId"), "action 不得铺开产品明细: " + row.getAction());
    }

    private void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

    private OperateLogDO singleRow() {
        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size(), "应恰好落一条审计行");
        return rows.get(0);
    }

}
