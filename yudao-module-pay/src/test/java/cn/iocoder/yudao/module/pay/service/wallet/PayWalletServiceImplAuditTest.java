package cn.iocoder.yudao.module.pay.service.wallet;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.pay.dal.dataobject.wallet.PayWalletDO;
import cn.iocoder.yudao.module.pay.dal.mysql.wallet.PayWalletMapper;
import cn.iocoder.yudao.module.pay.dal.redis.no.PayNoRedisDAO;
import cn.iocoder.yudao.module.pay.dal.redis.wallet.PayWalletLockRedisDAO;
import cn.iocoder.yudao.module.pay.service.order.PayOrderService;
import cn.iocoder.yudao.module.pay.service.refund.PayRefundService;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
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
 * Audit behaviour test for the admin wallet-balance adjustment: asserts real rows in system_operate_log.
 *
 * 管理员调整钱包余额的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({PayWalletServiceImpl.class, PayWalletTransactionServiceImpl.class,
        OperateLogServiceImpl.class, OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true) // 测试切片没有 Boot 的 AopAutoConfiguration
public class PayWalletServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private PayWalletServiceImpl walletService;

    @Resource
    private PayWalletMapper walletMapper;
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

    @BeforeEach
    public void stubRedisDependencies() throws Exception {
        // The H2 slice has no Redis: let the lock call through and stub the transaction number.
        // 用内存 DB 跑，锁与流水号的 Redis 依赖换成直通实现
        when(lockRedisDAO.lock(anyLong(), anyLong(), any())).thenAnswer(invocation ->
                ((Callable<?>) invocation.getArgument(2)).call());
        when(noRedisDAO.generate(anyString())).thenReturn("W0001");
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testUpdateWalletBalanceByAdmin_writesAuditRow() {
        PayWalletDO wallet = insertWallet(101L, 1000);
        mockLoginUser();

        walletService.updateWalletBalanceByAdmin(wallet.getId(), 2048L, 500);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(wallet.getId(), row.getBizId());
        assertEquals("PAY 钱包", row.getType());
        assertEquals("管理员调整钱包余额", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertTrue(row.getAction().contains("增加"), "action 应写明方向: " + row.getAction());
        assertTrue(row.getAction().contains("500"), "action 应写明金额: " + row.getAction());
        assertTrue(row.getAction().contains("1500"), "action 应写明变动后余额: " + row.getAction());
        assertEquals(1500, walletMapper.selectById(wallet.getId()).getBalance());
    }

    private PayWalletDO insertWallet(Long id, int balance) {
        PayWalletDO wallet = new PayWalletDO().setId(id).setUserId(2048L)
                .setUserType(UserTypeEnum.MEMBER.getValue()).setBalance(balance)
                .setFreezePrice(0).setTotalExpense(0).setTotalRecharge(0);
        walletMapper.insert(wallet);
        return wallet;
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
