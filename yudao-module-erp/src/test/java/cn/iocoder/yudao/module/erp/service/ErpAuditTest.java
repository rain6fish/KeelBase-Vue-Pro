package cn.iocoder.yudao.module.erp.service;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.erp.controller.admin.product.vo.unit.ErpProductUnitSaveReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.sale.vo.customer.ErpCustomerSaveReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.stock.vo.warehouse.ErpWarehouseSaveReqVO;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.erp.service.product.ErpProductUnitServiceImpl;
import cn.iocoder.yudao.module.erp.service.sale.ErpCustomerServiceImpl;
import cn.iocoder.yudao.module.erp.service.stock.ErpWarehouseServiceImpl;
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
 * ERP audit behaviour test: reads the actual rows in {@code system_operate_log},
 * proving the {@code @LogRecord} annotations on units, customers and warehouses really persist.
 *
 * ERP 业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明产品单位、客户与仓库上的 {@code @LogRecord} 真的落库。
 */
@Import({ErpProductUnitServiceImpl.class, ErpCustomerServiceImpl.class, ErpWarehouseServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class ErpAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private ErpProductUnitServiceImpl productUnitService;

    @Resource
    private ErpCustomerServiceImpl customerService;

    @Resource
    private ErpWarehouseServiceImpl warehouseService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private ErpProductService productService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testCreateProductUnit_writesOneAuditRow() {
        login();

        ErpProductUnitSaveReqVO reqVO = new ErpProductUnitSaveReqVO();
        reqVO.setName("个-" + System.nanoTime());
        Long unitId = productUnitService.createProductUnit(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("ERP 产品单位", row.getType());
        assertEquals("创建产品单位", row.getSubType());
        assertEquals(unitId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(unitId)));
    }

    @Test
    public void testCreateCustomer_writesOneAuditRow() {
        login();

        ErpCustomerSaveReqVO reqVO = new ErpCustomerSaveReqVO();
        reqVO.setName("客户-" + System.nanoTime());
        Long customerId = customerService.createCustomer(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("ERP 客户", row.getType());
        assertEquals("创建客户", row.getSubType());
        assertEquals(customerId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    @Test
    public void testCreateWarehouse_writesOneAuditRow() {
        login();

        ErpWarehouseSaveReqVO reqVO = new ErpWarehouseSaveReqVO();
        reqVO.setName("仓库-" + System.nanoTime());
        Long warehouseId = warehouseService.createWarehouse(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("ERP 仓库", row.getType());
        assertEquals("创建仓库", row.getSubType());
        assertEquals(warehouseId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    @Test
    public void testUpdateWarehouseDefaultStatus_writesOneAuditRow() {
        login();

        ErpWarehouseSaveReqVO reqVO = new ErpWarehouseSaveReqVO();
        reqVO.setName("仓库2-" + System.nanoTime());
        Long warehouseId = warehouseService.createWarehouse(reqVO);
        operateLogMapper.delete(null);

        warehouseService.updateWarehouseDefaultStatus(warehouseId, true);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("ERP 仓库", row.getType());
        assertEquals("更新仓库默认状态", row.getSubType());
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
