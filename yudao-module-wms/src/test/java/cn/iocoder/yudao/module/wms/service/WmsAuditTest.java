package cn.iocoder.yudao.module.wms.service;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import cn.iocoder.yudao.module.wms.controller.admin.md.item.vo.brand.WmsItemBrandSaveReqVO;
import cn.iocoder.yudao.module.wms.controller.admin.md.item.vo.category.WmsItemCategorySaveReqVO;
import cn.iocoder.yudao.module.wms.controller.admin.md.warehouse.vo.WmsWarehouseSaveReqVO;
import cn.iocoder.yudao.module.wms.service.md.item.WmsItemBrandServiceImpl;
import cn.iocoder.yudao.module.wms.service.md.item.WmsItemCategoryServiceImpl;
import cn.iocoder.yudao.module.wms.service.md.item.WmsItemService;
import cn.iocoder.yudao.module.wms.service.md.warehouse.WmsWarehouseServiceImpl;
import cn.iocoder.yudao.module.wms.service.order.check.WmsCheckOrderService;
import cn.iocoder.yudao.module.wms.service.order.movement.WmsMovementOrderService;
import cn.iocoder.yudao.module.wms.service.order.receipt.WmsReceiptOrderService;
import cn.iocoder.yudao.module.wms.service.order.shipment.WmsShipmentOrderService;
import cn.iocoder.yudao.module.wms.service.inventory.WmsInventoryService;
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
 * WMS audit behaviour test: reads the actual rows in {@code system_operate_log},
 * proving the {@code @LogRecord} annotations on the admin writes really persist.
 *
 * WMS 业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明品牌、分类与仓库上的 {@code @LogRecord} 真的落库。
 */
@Import({WmsItemBrandServiceImpl.class, WmsItemCategoryServiceImpl.class, WmsWarehouseServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class WmsAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private WmsItemBrandServiceImpl brandService;

    @Resource
    private WmsItemCategoryServiceImpl categoryService;

    @Resource
    private WmsWarehouseServiceImpl warehouseService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private WmsItemService itemService;
    @MockitoBean
    private WmsInventoryService inventoryService;
    @MockitoBean
    private WmsReceiptOrderService receiptOrderService;
    @MockitoBean
    private WmsShipmentOrderService shipmentOrderService;
    @MockitoBean
    private WmsMovementOrderService movementOrderService;
    @MockitoBean
    private WmsCheckOrderService checkOrderService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateItemBrand_writesOneAuditRow() {
        login();

        WmsItemBrandSaveReqVO reqVO = new WmsItemBrandSaveReqVO();
        reqVO.setCode("B-" + System.nanoTime());
        reqVO.setName("品牌");
        Long brandId = brandService.createItemBrand(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("WMS 商品品牌", row.getType());
        assertEquals("创建商品品牌", row.getSubType());
        assertEquals(brandId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(brandId)));
    }

    @Test
    public void testCreateItemCategory_writesOneAuditRow() {
        login();

        WmsItemCategorySaveReqVO reqVO = new WmsItemCategorySaveReqVO();
        reqVO.setCode("C-" + System.nanoTime());
        reqVO.setName("分类");
        Long categoryId = categoryService.createItemCategory(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("WMS 商品分类", row.getType());
        assertEquals("创建商品分类", row.getSubType());
        assertEquals(categoryId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    @Test
    public void testCreateWarehouse_writesOneAuditRow() {
        login();

        WmsWarehouseSaveReqVO reqVO = new WmsWarehouseSaveReqVO();
        reqVO.setCode("W-" + System.nanoTime());
        reqVO.setName("仓库");
        Long warehouseId = warehouseService.createWarehouse(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("WMS 仓库", row.getType());
        assertEquals("创建仓库", row.getSubType());
        assertEquals(warehouseId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
