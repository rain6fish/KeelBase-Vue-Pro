package cn.iocoder.yudao.module.pay.service.demo;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.pay.api.transfer.PayTransferApi;
import cn.iocoder.yudao.module.pay.api.transfer.dto.PayTransferCreateRespDTO;
import cn.iocoder.yudao.module.pay.controller.admin.demo.vo.withdraw.PayDemoWithdrawCreateReqVO;
import cn.iocoder.yudao.module.pay.dal.dataobject.demo.PayDemoWithdrawDO;
import cn.iocoder.yudao.module.pay.dal.mysql.demo.PayDemoWithdrawMapper;
import cn.iocoder.yudao.module.pay.enums.demo.PayDemoWithdrawStatusEnum;
import cn.iocoder.yudao.module.pay.enums.demo.PayDemoWithdrawTypeEnum;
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
 * Audit behaviour test for the demo withdraw transfer: asserts real rows in system_operate_log.
 *
 * 示例提现单转账的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 */
@Import({PayDemoWithdrawServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class PayDemoWithdrawServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private PayDemoWithdrawServiceImpl withdrawService;

    @Resource
    private PayDemoWithdrawMapper withdrawMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private PayTransferApi payTransferApi;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testTransferDemoWithdraw_writesAuditRow() {
        PayDemoWithdrawDO withdraw = insertWithdraw(301L, 300);
        when(payTransferApi.createTransfer(any())).thenReturn(new PayTransferCreateRespDTO().setId(8001L));
        mockLoginUser();

        withdrawService.transferDemoWithdraw(withdraw.getId(), 1024L);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(withdraw.getId(), row.getBizId());
        assertEquals("PAY 示例提现", row.getType());
        assertEquals("示例提现单转账", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertTrue(row.getAction().contains("300"), "action 应写明转账金额: " + row.getAction());
        assertTrue(row.getAction().contains("转出"), "action 应写明方向: " + row.getAction());
        assertEquals(8001L, withdrawMapper.selectById(withdraw.getId()).getPayTransferId());
    }

    @Test
    public void testCreateDemoWithdraw_writesAuditRow() {
        mockLoginUser();

        Long withdrawId = withdrawService.createDemoWithdraw(new PayDemoWithdrawCreateReqVO()
                .setSubject("测试提现").setPrice(300).setUserAccount("test@example.com")
                .setUserName("测试用户").setType(PayDemoWithdrawTypeEnum.WALLET.getType()));

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(1, rows.size());
        OperateLogDO row = rows.get(0);
        assertEquals(withdrawId, row.getBizId());
        assertEquals("PAY 示例提现", row.getType());
        assertEquals("创建示例提现单", row.getSubType());
        assertEquals(Long.valueOf(1024L), row.getUserId());
        assertTrue(row.getAction().contains("300"), "action 应写明金额: " + row.getAction());
    }

    private PayDemoWithdrawDO insertWithdraw(Long id, int price) {
        PayDemoWithdrawDO withdraw = new PayDemoWithdrawDO().setId(id).setSubject("测试提现")
                .setPrice(price).setUserAccount("test@example.com").setUserName("测试用户")
                .setType(PayDemoWithdrawTypeEnum.WALLET.getType())
                .setStatus(PayDemoWithdrawStatusEnum.WAITING.getStatus()).setTransferChannelCode("wallet");
        withdrawMapper.insert(withdraw);
        return withdraw;
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
