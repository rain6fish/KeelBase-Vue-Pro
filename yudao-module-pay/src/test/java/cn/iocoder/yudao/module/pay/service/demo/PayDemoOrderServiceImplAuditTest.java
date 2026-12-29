package cn.iocoder.yudao.module.pay.service.demo;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.pay.api.order.PayOrderApi;
import cn.iocoder.yudao.module.pay.api.refund.PayRefundApi;
import cn.iocoder.yudao.module.pay.controller.admin.demo.vo.order.PayDemoOrderCreateReqVO;
import cn.iocoder.yudao.module.pay.dal.dataobject.demo.PayDemoOrderDO;
import cn.iocoder.yudao.module.pay.dal.mysql.demo.PayDemoOrderMapper;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for the demo order refund: asserts real rows in system_operate_log.
 *
 * 示例订单退款的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({PayDemoOrderServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class PayDemoOrderServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private PayDemoOrderServiceImpl orderService;

    @Resource
    private PayDemoOrderMapper orderMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private PayOrderApi payOrderApi;
    @MockitoBean
    private PayRefundApi payRefundApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testRefundDemoOrder_writesAuditRow() {
        PayDemoOrderDO order = insertOrder(401L, 1000);
        when(payRefundApi.createRefund(any())).thenReturn(7001L);
        mockLoginUser();

        orderService.refundDemoOrder(order.getId(), "127.0.0.1");

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(order.getId(), row.getBizId());
        assertEquals("PAY 示例订单", row.getType());
        assertEquals("发起示例订单退款", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertTrue(row.getAction().contains("1000"), "action 应写明退款金额: " + row.getAction());
        assertTrue(row.getAction().contains("退回"), "action 应写明方向: " + row.getAction());
        assertEquals(7001L, orderMapper.selectById(order.getId()).getPayRefundId());
    }

    @Test
    public void testCreateDemoOrder_writesAuditRow() {
        when(payOrderApi.createOrder(any())).thenReturn(6001L);
        mockLoginUser();

        Long demoOrderId = orderService.createDemoOrder(1024L, new PayDemoOrderCreateReqVO().setSpuId(1L));

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(demoOrderId, row.getBizId());
        assertEquals("PAY 示例订单", row.getType());
        assertEquals("创建示例订单", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertTrue(row.getAction().contains("华为手机"), "action 应写明商品名: " + row.getAction());
        assertTrue(row.getAction().contains("1 分"), "action 应写明金额: " + row.getAction());
        assertEquals(6001L, orderMapper.selectById(demoOrderId).getPayOrderId());
    }

    private PayDemoOrderDO insertOrder(Long id, int price) {
        PayDemoOrderDO order = new PayDemoOrderDO().setId(id).setUserId(2048L).setSpuId(1L)
                .setSpuName("华为手机").setPrice(price).setPayStatus(true).setRefundPrice(0);
        orderMapper.insert(order);
        return order;
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
