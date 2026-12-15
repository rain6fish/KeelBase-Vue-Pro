package cn.iocoder.yudao.framework.web.core.handler;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageNotReadableException;

import static cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A body that is not valid UTF-8 JSON is the caller's mistake: 400, not the generic 500.
 *
 * <p>不是合法 UTF-8 JSON 的请求体是调用方的错：答 400，不是笼统的 500。
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler("test", null);

    /**
     * The shape measured on demo2 on 2026-12-15: a GBK body fails UTF-8 decoding and used to be
     * answered as "系统异常".
     *
     * <p>2026-12-15 在 demo2 上实测的形状：GBK 正文过不了 UTF-8 解码，过去被答成「系统异常」。
     */
    @Test
    void undecodableBody_answersBadRequest() {
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException(
                "JSON parse error: Invalid UTF-8 middle byte 0xe3", (HttpInputMessage) null);

        CommonResult<?> result = handler.methodArgumentTypeInvalidFormatExceptionHandler(ex);

        assertEquals(BAD_REQUEST.getCode(), result.getCode());
    }

}
