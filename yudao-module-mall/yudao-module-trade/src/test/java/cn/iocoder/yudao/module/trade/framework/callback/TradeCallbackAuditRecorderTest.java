package cn.iocoder.yudao.module.trade.framework.callback;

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
 * Pins the two things a trade-callback audit row must answer: who (the system, not a blank) and what
 * (which callback, on which order). Also pins that a failing writer never reaches the channel.
 *
 * 钉住交易回调审计行必须回答的两件事：谁（系统，而不是空白）与做了什么（哪条回调、对哪个订单）。
 * 同时钉住写入失败不会传给渠道。
 */
public class TradeCallbackAuditRecorderTest {

    private final OperateLogCommonApi operateLogApi = mock(OperateLogCommonApi.class);

    private final TradeCallbackAuditRecorder recorder = new TradeCallbackAuditRecorder(operateLogApi);

    @AfterEach
    public void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    public void testRecord_writesSystemIdentityAndRequestFacts() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/admin-api/trade/after-sale/update-refunded");
        request.addHeader("User-Agent", "JUnit");
        request.setRemoteAddr("127.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        recorder.record("售后已退款", "售后回调置为已退款：订单【9】，退款单【9】", 9L);

        ArgumentCaptor<OperateLogCreateReqDTO> captor = ArgumentCaptor.forClass(OperateLogCreateReqDTO.class);
        verify(operateLogApi).createOperateLogAsync(captor.capture());
        OperateLogCreateReqDTO row = captor.getValue();
        assertEquals(TradeCallbackAuditRecorder.SYSTEM_USER_ID, row.getUserId().longValue());
        assertEquals(UserTypeEnum.ADMIN.getValue(), row.getUserType());
        assertEquals(TradeCallbackAuditRecorder.TYPE, row.getType());
        assertEquals("售后已退款", row.getSubType());
        assertEquals(9L, row.getBizId().longValue());
        assertEquals("POST", row.getRequestMethod());
        assertEquals("/admin-api/trade/after-sale/update-refunded", row.getRequestUrl());
    }

    @Test
    public void testRecord_writerFailure_neverThrows() {
        doThrow(new RuntimeException("audit table down")).when(operateLogApi)
                .createOperateLogAsync(any(OperateLogCreateReqDTO.class));
        assertDoesNotThrow(() -> recorder.record("订单已支付", "订单【1】由支付回调置为已支付", 1L));
    }

}
