package cn.iocoder.yudao.module.mes.service.wm;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mes.controller.admin.wm.materialstock.vo.MesWmMaterialStockFreezeReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.wm.productsales.vo.MesWmProductSalesSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.wm.salesnotice.vo.MesWmSalesNoticeSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.wm.transfer.vo.MesWmTransferSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.wm.warehouse.vo.MesWmWarehouseSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.wm.materialstock.MesWmMaterialStockDO;
import cn.iocoder.yudao.module.mes.dal.mysql.wm.materialstock.MesWmMaterialStockMapper;
import cn.iocoder.yudao.module.mes.service.md.client.MesMdClientService;
import cn.iocoder.yudao.module.mes.service.md.item.MesMdItemService;
import cn.iocoder.yudao.module.mes.service.md.item.MesMdItemTypeService;
import cn.iocoder.yudao.module.mes.service.wm.barcode.MesWmBarcodeService;
import cn.iocoder.yudao.module.mes.service.wm.materialstock.MesWmMaterialStockServiceImpl;
import cn.iocoder.yudao.module.mes.service.wm.productsales.MesWmProductSalesDetailService;
import cn.iocoder.yudao.module.mes.service.wm.productsales.MesWmProductSalesLineService;
import cn.iocoder.yudao.module.mes.service.wm.productsales.MesWmProductSalesServiceImpl;
import cn.iocoder.yudao.module.mes.service.wm.salesnotice.MesWmSalesNoticeLineService;
import cn.iocoder.yudao.module.mes.service.wm.salesnotice.MesWmSalesNoticeServiceImpl;
import cn.iocoder.yudao.module.mes.service.wm.transfer.MesWmTransferDetailService;
import cn.iocoder.yudao.module.mes.service.wm.transfer.MesWmTransferLineService;
import cn.iocoder.yudao.module.mes.service.wm.transfer.MesWmTransferServiceImpl;
import cn.iocoder.yudao.module.mes.service.wm.transaction.MesWmTransactionService;
import cn.iocoder.yudao.module.mes.service.wm.warehouse.MesWmWarehouseAreaService;
import cn.iocoder.yudao.module.mes.service.wm.warehouse.MesWmWarehouseLocationService;
import cn.iocoder.yudao.module.mes.service.wm.warehouse.MesWmWarehouseServiceImpl;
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

import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomPojo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Wm warehouse / sales notice / transfer / material stock audit behaviour test: reads the actual rows
 * in {@code system_operate_log}, proving the master-data and stock annotations really persist.
 *
 * 仓储仓库、发货通知、转移单与库存台账业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明这些主数据与库存上的 {@code @LogRecord} 真的落库。
 */
@Import({MesWmWarehouseServiceImpl.class, MesWmSalesNoticeServiceImpl.class,
        MesWmTransferServiceImpl.class, MesWmMaterialStockServiceImpl.class,
        MesWmProductSalesServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class MesWmMasterDataAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private MesWmWarehouseServiceImpl warehouseService;

    @Resource
    private MesWmSalesNoticeServiceImpl salesNoticeService;

    @Resource
    private MesWmTransferServiceImpl transferService;

    @Resource
    private MesWmMaterialStockServiceImpl materialStockService;

    @Resource
    private MesWmProductSalesServiceImpl productSalesService;

    @Resource
    private MesWmMaterialStockMapper materialStockMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private MesWmBarcodeService barcodeService;
    @MockitoBean
    private MesMdClientService clientService;
    @MockitoBean
    private MesMdItemService itemService;
    @MockitoBean
    private MesMdItemTypeService itemTypeService;
    @MockitoBean
    private MesWmWarehouseAreaService warehouseAreaService;
    @MockitoBean
    private MesWmWarehouseLocationService warehouseLocationService;
    @MockitoBean
    private MesWmSalesNoticeLineService salesNoticeLineService;
    @MockitoBean
    private MesWmTransferLineService transferLineService;
    @MockitoBean
    private MesWmTransferDetailService transferDetailService;
    @MockitoBean
    private MesWmTransactionService wmTransactionService;
    @MockitoBean
    private MesWmProductSalesLineService productSalesLineService;
    @MockitoBean
    private MesWmProductSalesDetailService productSalesDetailService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateWarehouse_writesOneAuditRow() {
        login();

        MesWmWarehouseSaveReqVO reqVO = new MesWmWarehouseSaveReqVO();
        reqVO.setCode("WH-" + System.nanoTime());
        reqVO.setName("仓库-" + System.nanoTime());
        Long warehouseId = warehouseService.createWarehouse(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 仓库", row.getType());
        assertEquals("创建仓库", row.getSubType());
        assertEquals(warehouseId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(warehouseId)));
    }

    @Test
    public void testCreateSalesNotice_writesOneAuditRow() {
        login();

        MesWmSalesNoticeSaveReqVO reqVO = new MesWmSalesNoticeSaveReqVO();
        reqVO.setCode("SN-" + System.nanoTime());
        Long noticeId = salesNoticeService.createSalesNotice(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 发货通知单", row.getType());
        assertEquals("创建发货通知单", row.getSubType());
        assertEquals(noticeId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    @Test
    public void testCreateTransfer_writesOneAuditRow() {
        login();

        MesWmTransferSaveReqVO reqVO = new MesWmTransferSaveReqVO();
        reqVO.setCode("TR-" + System.nanoTime());
        Long transferId = transferService.createTransfer(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 转移单", row.getType());
        assertEquals("创建转移单", row.getSubType());
        assertEquals(transferId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    @Test
    public void testUpdateMaterialStockFrozen_writesOneAuditRow() {
        login();

        MesWmMaterialStockDO stock = randomPojo(MesWmMaterialStockDO.class);
        materialStockMapper.insert(stock);
        Long stockId = stock.getId();

        MesWmMaterialStockFreezeReqVO reqVO = new MesWmMaterialStockFreezeReqVO();
        reqVO.setId(stockId);
        reqVO.setFrozen(true);
        materialStockService.updateMaterialStockFrozen(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 库存台账", row.getType());
        assertEquals("更新库存冻结状态", row.getSubType());
        assertEquals(stockId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    @Test
    public void testCreateProductSales_writesOneAuditRow() {
        login();

        MesWmProductSalesSaveReqVO reqVO = new MesWmProductSalesSaveReqVO();
        reqVO.setCode("PS-" + System.nanoTime());
        Long salesId = productSalesService.createProductSales(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 销售出库", row.getType());
        assertEquals("创建销售出库单", row.getSubType());
        assertEquals(salesId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
