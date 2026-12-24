package cn.iocoder.yudao.module.pay.service.app;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.pay.controller.admin.app.vo.PayAppCreateReqVO;
import cn.iocoder.yudao.module.pay.controller.admin.app.vo.PayAppUpdateReqVO;
import cn.iocoder.yudao.module.pay.service.order.PayOrderService;
import cn.iocoder.yudao.module.pay.service.refund.PayRefundService;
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
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * 支付应用四条写接口的业务审计行为测试：断言 {@code system_operate_log} 真落行。
 *
 * Audit behaviour test for the four pay-app writes: asserts real rows in system_operate_log.
 */
@Import({PayAppServiceImpl.class, OperateLogServiceImpl.class, OperateLogApiImpl.class,
        YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class PayAppServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private PayAppServiceImpl appService;

    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private PayOrderService orderService;
    @MockitoBean
    private PayRefundService refundService;

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testAppLifecycle_writesFourRows() {
        mockLoginUser();
        when(orderService.getOrderCountByAppId(anyLong())).thenReturn(0L);
        when(refundService.getRefundCountByAppId(anyLong())).thenReturn(0L);

        PayAppCreateReqVO createReqVO = new PayAppCreateReqVO();
        createReqVO.setName("app-a");
        createReqVO.setAppKey("key-a");
        createReqVO.setStatus(0);
        Long id = appService.createApp(createReqVO);

        PayAppUpdateReqVO updateReqVO = new PayAppUpdateReqVO();
        updateReqVO.setId(id);
        updateReqVO.setName("app-b");
        updateReqVO.setAppKey("key-a");
        updateReqVO.setStatus(0);
        appService.updateApp(updateReqVO);
        appService.updateAppStatus(id, 1);
        appService.deleteApp(id);

        List<OperateLogDO> rows = operateLogMapper.selectList(null);
        assertEquals(4, rows.size());
        assertEquals(Set.of("创建支付应用", "更新支付应用", "更新支付应用状态", "删除支付应用"),
                rows.stream().map(OperateLogDO::getSubType).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(row -> id.equals(row.getBizId())));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("app-b")));
        assertTrue(rows.stream().anyMatch(row -> row.getAction().contains("从 0 改为 1")),
                "状态变更应能读出旧值与新值: " + rows);
        assertNull(appService.getApp(id));
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
