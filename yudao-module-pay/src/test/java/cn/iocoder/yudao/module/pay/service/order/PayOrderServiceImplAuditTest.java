package cn.iocoder.yudao.module.pay.service.order;

import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.operatelog.config.YudaoOperateLogConfiguration;
import cn.iocoder.yudao.framework.security.core.LoginUser;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.pay.controller.admin.channel.vo.PayChannelCreateReqVO;
import cn.iocoder.yudao.module.pay.controller.admin.order.vo.PayOrderSubmitReqVO;
import cn.iocoder.yudao.module.pay.dal.dataobject.order.PayOrderDO;
import cn.iocoder.yudao.module.pay.dal.mysql.order.PayOrderMapper;
import cn.iocoder.yudao.module.pay.dal.redis.no.PayNoRedisDAO;
import cn.iocoder.yudao.module.pay.framework.pay.config.PayProperties;
import cn.iocoder.yudao.module.pay.framework.pay.core.client.PayClient;
import cn.iocoder.yudao.module.pay.framework.pay.core.client.PayClientFactory;
import cn.iocoder.yudao.module.pay.service.app.PayAppService;
import cn.iocoder.yudao.module.pay.service.channel.PayChannelServiceImpl;
import cn.iocoder.yudao.module.pay.service.notify.PayNotifyService;
import cn.iocoder.yudao.module.system.api.logger.OperateLogApiImpl;
import cn.iocoder.yudao.module.system.dal.dataobject.logger.OperateLogDO;
import cn.iocoder.yudao.module.system.dal.mysql.logger.OperateLogMapper;
import cn.iocoder.yudao.module.system.service.logger.OperateLogServiceImpl;
import jakarta.annotation.Resource;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 管理端提交支付单的行为审计测试：断言 {@code system_operate_log} 真落行。
 *
 * Audit behaviour test for the admin order submit: asserts a real row in system_operate_log.
 */
@Import({PayOrderServiceImpl.class, PayChannelServiceImpl.class, OperateLogServiceImpl.class,
        OperateLogApiImpl.class, YudaoOperateLogConfiguration.class})
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class PayOrderServiceImplAuditTest extends BaseDbUnitTest {

    @Resource
    private PayOrderServiceImpl orderService;
    @Resource
    private PayChannelServiceImpl channelService;
    @Resource
    private PayOrderMapper orderMapper;
    @Resource
    private OperateLogMapper operateLogMapper;

    @MockitoBean
    private PayProperties payProperties;
    @MockitoBean
    private PayNoRedisDAO noRedisDAO;
    @MockitoBean
    private PayAppService appService;
    @MockitoBean
    private PayNotifyService notifyService;
    @MockitoBean
    private PayClientFactory payClientFactory;
    @MockitoBean
    private Validator validator;

    @BeforeEach
    public void stubChannelAndClient() {
        lenient().when(validator.validate(any())).thenReturn(java.util.Set.of());
        lenient().when(payProperties.getOrderNotifyUrl()).thenReturn("http://pay.local/notify");
        lenient().when(payProperties.getOrderNoPrefix()).thenReturn("P");
        lenient().when(noRedisDAO.generate(any())).thenReturn("P0001");
        PayClient<?> payClient = mock(PayClient.class);
        lenient().when(payClientFactory.getPayClient(anyLong())).thenReturn(payClient);
        lenient().when(payClientFactory.createOrUpdatePayClient(anyLong(), anyString(), any()))
                .thenReturn(payClient);
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void testSubmitOrder_writesOneRowAnchoredOnOrder() {
        mockLoginUser();
        PayChannelCreateReqVO channelReqVO = new PayChannelCreateReqVO();
        channelReqVO.setAppId(1L);
        channelReqVO.setCode("none");
        channelReqVO.setConfig("{}");
        channelReqVO.setStatus(0);
        channelReqVO.setFeeRate(0.006);
        channelService.createChannel(channelReqVO);

        PayOrderDO order = new PayOrderDO().setAppId(1L).setMerchantOrderId("M-1")
                .setSubject("subject").setBody("body").setNotifyUrl("http://biz.local/notify")
                .setPrice(100).setStatus(0).setUserIp("127.0.0.1").setRefundPrice(0)
                .setExpireTime(LocalDateTime.now().plusHours(1));
        orderMapper.insert(order);

        PayOrderSubmitReqVO submitReqVO = new PayOrderSubmitReqVO();
        submitReqVO.setId(order.getId());
        submitReqVO.setChannelCode("none");
        orderService.submitOrder(submitReqVO, "127.0.0.1");

        List<OperateLogDO> rows = operateLogMapper.selectList(null).stream()
                .filter(row -> "提交支付单".equals(row.getSubType())).toList();
        assertEquals(1, rows.size());
        assertEquals(order.getId(), rows.get(0).getBizId());
        assertTrue(rows.get(0).getAction().contains("none"), "action 应含渠道编码: " + rows.get(0).getAction());
    }

    private static void mockLoginUser() {
        LoginUser loginUser = new LoginUser();
        loginUser.setId(1024L);
        loginUser.setUserType(UserTypeEnum.ADMIN.getValue());
        SecurityFrameworkUtils.setLoginUser(loginUser, new MockHttpServletRequest());
    }

}
