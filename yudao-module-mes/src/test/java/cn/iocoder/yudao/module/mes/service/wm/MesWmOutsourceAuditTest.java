package cn.iocoder.yudao.module.mes.service.wm;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mes.controller.admin.wm.outsourcereceipt.vo.MesWmOutsourceReceiptSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.wm.productreceipt.vo.MesWmProductReceiptSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.wm.outsourceissue.MesWmOutsourceIssueDO;
import cn.iocoder.yudao.module.mes.dal.mysql.wm.outsourceissue.MesWmOutsourceIssueMapper;
import cn.iocoder.yudao.module.mes.enums.wm.MesWmOutsourceIssueStatusEnum;
import cn.iocoder.yudao.module.mes.service.md.autocode.MesMdAutoCodeRecordService;
import cn.iocoder.yudao.module.mes.service.md.item.MesMdItemService;
import cn.iocoder.yudao.module.mes.service.md.vendor.MesMdVendorService;
import cn.iocoder.yudao.module.mes.service.pro.workorder.MesProWorkOrderService;
import cn.iocoder.yudao.module.mes.service.wm.outsourceissue.MesWmOutsourceIssueDetailService;
import cn.iocoder.yudao.module.mes.service.wm.outsourceissue.MesWmOutsourceIssueLineService;
import cn.iocoder.yudao.module.mes.service.wm.outsourceissue.MesWmOutsourceIssueServiceImpl;
import cn.iocoder.yudao.module.mes.service.wm.outsourcereceipt.MesWmOutsourceReceiptDetailService;
import cn.iocoder.yudao.module.mes.service.wm.outsourcereceipt.MesWmOutsourceReceiptLineService;
import cn.iocoder.yudao.module.mes.service.wm.outsourcereceipt.MesWmOutsourceReceiptServiceImpl;
import cn.iocoder.yudao.module.mes.service.wm.productreceipt.MesWmProductReceiptDetailService;
import cn.iocoder.yudao.module.mes.service.wm.productreceipt.MesWmProductReceiptLineService;
import cn.iocoder.yudao.module.mes.service.wm.productreceipt.MesWmProductReceiptServiceImpl;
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

import static cn.iocoder.yudao.framework.test.core.util.RandomUtils.randomPojo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Wm product receipt / outsource issue / outsource receipt audit behaviour test: reads the actual rows
 * in {@code system_operate_log}, proving the {@code @LogRecord} annotations really persist.
 *
 * 仓储产品收货、外协发料与外协入库业务审计行为测试：读 {@code system_operate_log} 的实际行，
 * 证明这些 {@code @LogRecord} 注解真的落库。
 */
@Import({MesWmProductReceiptServiceImpl.class, MesWmOutsourceIssueServiceImpl.class,
        MesWmOutsourceReceiptServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class MesWmOutsourceAuditTest extends BaseDbUnitTest {

    private static final Long LOGIN_USER_ID = 1024L;

    @Resource
    private MesWmProductReceiptServiceImpl productReceiptService;

    @Resource
    private MesWmOutsourceIssueServiceImpl outsourceIssueService;

    @Resource
    private MesWmOutsourceReceiptServiceImpl outsourceReceiptService;

    @Resource
    private MesWmOutsourceIssueMapper outsourceIssueMapper;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private MesWmProductReceiptLineService productReceiptLineService;
    @MockitoBean
    private MesWmProductReceiptDetailService productReceiptDetailService;
    @MockitoBean
    private MesWmOutsourceIssueLineService outsourceIssueLineService;
    @MockitoBean
    private MesWmOutsourceIssueDetailService outsourceIssueDetailService;
    @MockitoBean
    private MesWmOutsourceReceiptLineService outsourceReceiptLineService;
    @MockitoBean
    private MesWmOutsourceReceiptDetailService outsourceReceiptDetailService;
    @MockitoBean
    private MesWmTransactionService wmTransactionService;
    @MockitoBean
    private MesMdVendorService vendorService;
    @MockitoBean
    private MesMdAutoCodeRecordService autoCodeRecordService;
    @MockitoBean
    private MesMdItemService itemService;
    @MockitoBean
    private MesProWorkOrderService workOrderService;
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
    public void testCreateProductReceipt_writesOneAuditRow() {
        login();

        MesWmProductReceiptSaveReqVO reqVO = new MesWmProductReceiptSaveReqVO();
        reqVO.setCode("PR-" + System.nanoTime());
        Long receiptId = productReceiptService.createProductReceipt(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 产品收货", row.getType());
        assertEquals("创建产品收货单", row.getSubType());
        assertEquals(receiptId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(receiptId)));
    }

    @Test
    public void testCancelOutsourceIssue_writesOneAuditRow() {
        login();

        MesWmOutsourceIssueDO issue = randomPojo(MesWmOutsourceIssueDO.class, o ->
                o.setStatus(MesWmOutsourceIssueStatusEnum.PREPARE.getStatus()));
        outsourceIssueMapper.insert(issue);
        Long issueId = issue.getId();

        outsourceIssueService.cancelOutsourceIssue(issueId);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 外协发料", row.getType());
        assertEquals("取消外协发料单", row.getSubType());
        assertEquals(issueId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
    }

    @Test
    public void testCreateOutsourceReceipt_writesOneAuditRow() {
        login();

        MesWmOutsourceReceiptSaveReqVO reqVO = new MesWmOutsourceReceiptSaveReqVO();
        reqVO.setCode("OR-" + System.nanoTime());
        Long receiptId = outsourceReceiptService.createOutsourceReceipt(reqVO);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals("MES 外协入库", row.getType());
        assertEquals("创建外协入库单", row.getSubType());
        assertEquals(receiptId, row.getBizId());
        assertEquals(LOGIN_USER_ID, row.getUserId());
        assertTrue(row.getAction().contains(String.valueOf(receiptId)));
    }

    private void login() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(LOGIN_USER_ID);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
