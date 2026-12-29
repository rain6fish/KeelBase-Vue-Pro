package cn.iocoder.yudao.module.pay.service.wallet;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.pay.api.refund.PayRefundApi;
import cn.iocoder.yudao.module.pay.controller.app.wallet.vo.recharge.AppPayWalletRechargeCreateReqVO;
import cn.iocoder.yudao.module.pay.dal.dataobject.wallet.PayWalletDO;
import cn.iocoder.yudao.module.pay.dal.dataobject.wallet.PayWalletRechargeDO;
import cn.iocoder.yudao.module.pay.dal.mysql.wallet.PayWalletMapper;
import cn.iocoder.yudao.module.pay.dal.mysql.wallet.PayWalletRechargeMapper;
import cn.iocoder.yudao.module.pay.dal.redis.no.PayNoRedisDAO;
import cn.iocoder.yudao.module.pay.dal.redis.wallet.PayWalletLockRedisDAO;
import cn.iocoder.yudao.module.pay.framework.pay.config.PayProperties;
import cn.iocoder.yudao.module.pay.service.order.PayOrderService;
import cn.iocoder.yudao.module.pay.service.refund.PayRefundService;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.api.social.SocialClientApi;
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
import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Audit behaviour test for the wallet recharge refund: asserts real rows in system_operate_log.
 *
 * 钱包充值退款的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({PayWalletRechargeServiceImpl.class, PayWalletServiceImpl.class,
        PayWalletTransactionServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class PayWalletRechargeServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private PayWalletRechargeServiceImpl rechargeService;

    @Resource
    private PayWalletMapper walletMapper;
    @Resource
    private PayWalletRechargeMapper rechargeMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private PayWalletLockRedisDAO lockRedisDAO;
    @MockitoBean
    private PayNoRedisDAO noRedisDAO;
    @MockitoBean
    private PayOrderService orderService;
    @MockitoBean
    private PayRefundService refundService;
    @MockitoBean
    private PayWalletRechargePackageService rechargePackageService;
    @MockitoBean
    private SocialClientApi socialClientApi;
    @MockitoBean
    private PayRefundApi payRefundApi;
    @MockitoBean
    private PayProperties payProperties;

    @BeforeEach
    public void stubRedisDependencies() throws Exception {
        when(lockRedisDAO.lock(anyLong(), anyLong(), any())).thenAnswer(invocation ->
                ((Callable<?>) invocation.getArgument(2)).call());
        when(noRedisDAO.generate(anyString())).thenReturn("W0001");
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testRefundWalletRecharge_writesAuditRow() {
        PayWalletDO wallet = insertWallet(101L, 1000);
        PayWalletRechargeDO recharge = insertRecharge(201L, wallet.getId(), 500);
        when(payRefundApi.createRefund(any())).thenReturn(9001L);
        mockLoginUser();

        rechargeService.refundWalletRecharge(recharge.getId(), "127.0.0.1");

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(recharge.getId(), row.getBizId());
        assertEquals("PAY 钱包充值", row.getType());
        assertEquals("发起钱包充值退款", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertTrue(row.getAction().contains("500"), "action 应写明退款金额: " + row.getAction());
        assertTrue(row.getAction().contains("减少"), "action 应写明方向: " + row.getAction());
        assertEquals(500, walletMapper.selectById(wallet.getId()).getFreezePrice());
        assertEquals(9001L, rechargeMapper.selectById(recharge.getId()).getPayRefundId());
    }

    @Test
    public void testCreateWalletRecharge_writesAuditRow() {
        when(orderService.createOrder(any())).thenReturn(7001L);
        mockLoginUser();

        PayWalletRechargeDO recharge = rechargeService.createWalletRecharge(1024L,
                UserTypeEnum.MEMBER.getValue(), "127.0.0.1",
                new AppPayWalletRechargeCreateReqVO().setPayPrice(300));

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(recharge.getId(), row.getBizId());
        assertEquals("PAY 钱包充值", row.getType());
        assertEquals("创建钱包充值单", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertTrue(row.getAction().contains("300"), "action 应写明支付金额: " + row.getAction());
        assertTrue(row.getAction().contains("钱包【" + recharge.getWalletId() + "】"), "action 应写明钱包编号: " + row.getAction());
        assertEquals(7001L, rechargeMapper.selectById(recharge.getId()).getPayOrderId());
    }

    private PayWalletDO insertWallet(Long id, int balance) {
        PayWalletDO wallet = new PayWalletDO().setId(id).setUserId(2048L)
                .setUserType(UserTypeEnum.MEMBER.getValue()).setBalance(balance)
                .setFreezePrice(0).setTotalExpense(0).setTotalRecharge(0);
        walletMapper.insert(wallet);
        return wallet;
    }

    private PayWalletRechargeDO insertRecharge(Long id, Long walletId, int price) {
        PayWalletRechargeDO recharge = new PayWalletRechargeDO().setId(id).setWalletId(walletId)
                .setTotalPrice(price).setPayPrice(price).setBonusPrice(0).setPayStatus(true);
        rechargeMapper.insert(recharge);
        return recharge;
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
