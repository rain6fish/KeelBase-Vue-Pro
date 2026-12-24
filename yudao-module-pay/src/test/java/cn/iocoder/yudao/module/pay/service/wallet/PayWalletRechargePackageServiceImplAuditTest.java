package cn.iocoder.yudao.module.pay.service.wallet;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.pay.controller.admin.wallet.vo.rechargepackage.WalletRechargePackageCreateReqVO;
import cn.iocoder.yudao.module.pay.controller.admin.wallet.vo.rechargepackage.WalletRechargePackageUpdateReqVO;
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

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 钱包充值套餐三条写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 *
 * Audit behaviour test for the three recharge-package writes: asserts real rows in system_operate_log.
 */
@Import({PayWalletRechargePackageServiceImpl.class, OperateLogServiceImpl.class,
        OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class PayWalletRechargePackageServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private PayWalletRechargePackageServiceImpl packageService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testPackageLifecycle_writesThreeRowsWithPrices() {
        mockLoginUser();

        WalletRechargePackageCreateReqVO createReqVO = new WalletRechargePackageCreateReqVO();
        createReqVO.setName("pkg-a");
        createReqVO.setPayPrice(1000);
        createReqVO.setBonusPrice(100);
        createReqVO.setStatus((byte) 0);
        Long id = packageService.createWalletRechargePackage(createReqVO);

        WalletRechargePackageUpdateReqVO updateReqVO = new WalletRechargePackageUpdateReqVO();
        updateReqVO.setId(id);
        updateReqVO.setName("pkg-b");
        updateReqVO.setPayPrice(2000);
        updateReqVO.setBonusPrice(200);
        updateReqVO.setStatus((byte) 0);
        packageService.updateWalletRechargePackage(updateReqVO);
        packageService.deleteWalletRechargePackage(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(3, rows.size());
        assertEquals(Set.of("创建充值套餐", "更新充值套餐", "删除充值套餐"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("pkg-b")));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("2000")),
                "action 应含支付价格: " + rows);
        assertNull(packageService.getWalletRechargePackage(id));
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
