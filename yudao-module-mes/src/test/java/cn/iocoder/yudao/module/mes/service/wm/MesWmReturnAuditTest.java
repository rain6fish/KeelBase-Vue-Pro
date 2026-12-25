package cn.iocoder.yudao.module.mes.service.wm;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mes.controller.admin.wm.returnissue.vo.MesWmReturnIssueSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.wm.returnsales.vo.MesWmReturnSalesSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.wm.returnvendor.vo.MesWmReturnVendorSaveReqVO;
import cn.iocoder.yudao.module.mes.service.md.client.MesMdClientService;
import cn.iocoder.yudao.module.mes.service.md.item.MesMdItemService;
import cn.iocoder.yudao.module.mes.service.md.vendor.MesMdVendorService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationService;
import cn.iocoder.yudao.module.mes.service.pro.workorder.MesProWorkOrderService;
import cn.iocoder.yudao.module.mes.service.wm.returnissue.MesWmReturnIssueDetailService;
import cn.iocoder.yudao.module.mes.service.wm.returnissue.MesWmReturnIssueLineService;
import cn.iocoder.yudao.module.mes.service.wm.returnissue.MesWmReturnIssueServiceImpl;
import cn.iocoder.yudao.module.mes.service.wm.returnsales.MesWmReturnSalesDetailService;
import cn.iocoder.yudao.module.mes.service.wm.returnsales.MesWmReturnSalesLineService;
import cn.iocoder.yudao.module.mes.service.wm.returnsales.MesWmReturnSalesServiceImpl;
import cn.iocoder.yudao.module.mes.service.wm.returnvendor.MesWmReturnVendorDetailService;
import cn.iocoder.yudao.module.mes.service.wm.returnvendor.MesWmReturnVendorLineService;
import cn.iocoder.yudao.module.mes.service.wm.returnvendor.MesWmReturnVendorServiceImpl;
import cn.iocoder.yudao.module.mes.service.wm.transaction.MesWmTransactionService;
import cn.iocoder.yudao.module.mes.service.wm.warehouse.MesWmWarehouseAreaService;
import cn.iocoder.yudao.module.mes.service.wm.warehouse.MesWmWarehouseLocationService;
import cn.iocoder.yudao.module.mes.service.wm.warehouse.MesWmWarehouseService;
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
 * Wm return issue / sales / vendor audit behaviour test: reads the actual rows in {@code system_operate_log},
 * proving the {@code @LogRecord} annotations on the three return documents really persist.
 *
 * 仓储生产退料、销售退货与供应商退货业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明三种退货单上的 {@code @LogRecord} 真的落库。
 */
@Import({MesWmReturnIssueServiceImpl.class, MesWmReturnSalesServiceImpl.class,
        MesWmReturnVendorServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class MesWmReturnAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private MesWmReturnIssueServiceImpl returnIssueService;

    @Resource
    private MesWmReturnSalesServiceImpl returnSalesService;

    @Resource
    private MesWmReturnVendorServiceImpl returnVendorService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private MesWmReturnIssueLineService returnIssueLineService;
    @MockitoBean
    private MesWmReturnIssueDetailService returnIssueDetailService;
    @MockitoBean
    private MesWmReturnSalesLineService returnSalesLineService;
    @MockitoBean
    private MesWmReturnSalesDetailService returnSalesDetailService;
    @MockitoBean
    private MesWmReturnVendorLineService returnVendorLineService;
    @MockitoBean
    private MesWmReturnVendorDetailService returnVendorDetailService;
    @MockitoBean
    private MesMdWorkstationService workstationService;
    @MockitoBean
    private MesProWorkOrderService workOrderService;
    @MockitoBean
    private MesMdItemService itemService;
    @MockitoBean
    private MesMdClientService clientService;
    @MockitoBean
    private MesMdVendorService vendorService;
    @MockitoBean
    private MesWmTransactionService wmTransactionService;
    @MockitoBean
    private MesWmWarehouseService warehouseService;
    @MockitoBean
    private MesWmWarehouseLocationService warehouseLocationService;
    @MockitoBean
    private MesWmWarehouseAreaService warehouseAreaService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateReturnIssue_writesOneAuditRow() {
        login();

        MesWmReturnIssueSaveReqVO reqVO = new MesWmReturnIssueSaveReqVO();
        reqVO.setCode("RI-" + System.nanoTime());
        Long returnId = returnIssueService.createReturnIssue(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 生产退料", row.getType());
        assertEquals("创建生产退料单", row.getSubType());
        assertEquals(returnId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(returnId)));
    }

    @Test
    public void testCreateReturnSales_writesOneAuditRow() {
        login();

        MesWmReturnSalesSaveReqVO reqVO = new MesWmReturnSalesSaveReqVO();
        reqVO.setCode("RS-" + System.nanoTime());
        Long returnId = returnSalesService.createReturnSales(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 销售退货", row.getType());
        assertEquals("创建销售退货单", row.getSubType());
        assertEquals(returnId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(returnId)));
    }

    @Test
    public void testCreateReturnVendor_writesOneAuditRow() {
        login();

        MesWmReturnVendorSaveReqVO reqVO = new MesWmReturnVendorSaveReqVO();
        reqVO.setCode("RV-" + System.nanoTime());
        Long returnId = returnVendorService.createReturnVendor(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 供应商退货", row.getType());
        assertEquals("创建供应商退货单", row.getSubType());
        assertEquals(returnId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(returnId)));
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
