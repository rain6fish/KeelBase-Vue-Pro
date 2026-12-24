package cn.iocoder.yudao.module.pay.framework.callback;

import cn.iocoder.yudao.framework.common.biz.system.logger.OperateLogCommonApi;
import cn.iocoder.yudao.framework.common.biz.system.logger.dto.OperateLogCreateReqDTO;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Pins the two things a payment-callback audit row must answer: who (the system, not a blank) and what
 * (which callback, on which object). Also pins that a failing writer never reaches the channel.
 *
 * 钉住支付回调审计行必须回答的两件事：谁（系统，而不是空白）与做了什么（哪条回调、对哪个对象）。
 * 同时钉住写入失败不会传给渠道。
 */
public class PayCallbackAuditRecorderTest {

    private final OperateLogCommonApi operateLogApi = mock(OperateLogCommonApi.class);

    private final PayCallbackAuditRecorder recorder = new PayCallbackAuditRecorder(operateLogApi);

    @AfterEach
    public void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    public void testRecord_writesSystemIdentityAndRequestFacts() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/admin-api/pay/wallet-recharge/update-paid");
        request.addHeader("User-Agent", "JUnit");
        request.setRemoteAddr("127.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        recorder.record("钱包充值已支付", "钱包充值【7】由支付回调置为已支付", 7L);

        ArgumentCaptor<OperateLogCreateReqDTO> captor = ArgumentCaptor.forClass(OperateLogCreateReqDTO.class);
        verify(operateLogApi).createOperateLogAsync(captor.capture());
        OperateLogCreateReqDTO row = captor.getValue();
        assertEquals(PayCallbackAuditRecorder.SYSTEM_USER_ID, row.getUserId().longValue());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertEquals(PayCallbackAuditRecorder.TYPE, row.getType());
        assertEquals("钱包充值已支付", row.getSubType());
        assertEquals(7L, row.getBizId().longValue());
        assertEquals("钱包充值【7】由支付回调置为已支付", row.getAction());
        assertEquals("POST", row.getRequestMethod());
        assertEquals("/admin-api/pay/wallet-recharge/update-paid", row.getRequestUrl());
        assertEquals("JUnit", row.getUserAgent());
    }

    @Test
    public void testRecord_withoutRequest_fillsPlaceholders() {
        recorder.record("钱包充值已退款", "钱包充值【8】由退款回调置为已退款", 8L);

        ArgumentCaptor<OperateLogCreateReqDTO> captor = ArgumentCaptor.forClass(OperateLogCreateReqDTO.class);
        verify(operateLogApi).createOperateLogAsync(captor.capture());
        assertEquals("-", captor.getValue().getRequestMethod());
        assertEquals("-", captor.getValue().getRequestUrl());
    }

    @Test
    public void testRecord_writerFailure_neverThrows() {
        doThrow(new RuntimeException("audit table down")).when(operateLogApi)
                .createOperateLogAsync(any(OperateLogCreateReqDTO.class));
        assertDoesNotThrow(() -> recorder.record("支付渠道回调：支付单", "收到支付渠道【1】的回调", 1L));
    }

}
