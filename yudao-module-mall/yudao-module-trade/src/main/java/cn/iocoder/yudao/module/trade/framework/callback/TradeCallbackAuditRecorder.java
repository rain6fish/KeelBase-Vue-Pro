// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.module.trade.framework.callback;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.biz.system.logger.OperateLogCommonApi;
import cn.iocoder.yudao.framework.common.biz.system.logger.dto.OperateLogCreateReqDTO;
import cn.iocoder.yudao.framework.common.enums.UserTypeEnum;
import cn.iocoder.yudao.framework.common.util.monitor.TracerUtils;
import cn.iocoder.yudao.framework.common.util.servlet.ServletUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Writes one business audit row for a trade payment callback that has already changed state.
 *
 * <p><b>Why a hand-written row instead of {@code @LogRecord}.</b> Every trade callback is
 * {@code @PermitAll}: no login user exists, and the annotation-driven writer takes the operator from the
 * security context only — with nobody logged in the row would carry no {@code user_id} and the
 * {@code NOT NULL} column would reject it asynchronously, once per callback. So the identity is stated
 * here instead: {@link #SYSTEM_USER_ID}, the same "no human, this is the system" sentinel the runtime
 * uses. Anything thrown while writing is logged and swallowed — the callback's answer is the channel's
 * answer, and the trail is a side channel, never the result.
 *
 * 为已经改变状态的交易回调写一行业务审计。
 *
 * <p><b>为什么手写一行、不用 {@code @LogRecord}。</b>每个交易回调都是 {@code @PermitAll}：没有登录用户，
 * 而注解驱动的写入只从安全上下文取操作人 —— 无人登录时行里没有 {@code user_id}，非空列会在异步线程里
 * 把这次插入拒掉，且每次回调拒一次。故身份在这里写明：{@link #SYSTEM_USER_ID}，与运行时同一个
 * 「没有人、这是系统」的哨兵。写入过程抛出的任何异常都只记日志、不外抛 —— 回调给渠道的答复就是最终答复，
 * 留痕是旁路，不是结果。
 */
@Component
@Slf4j
public class TradeCallbackAuditRecorder {

    /** The module type every trade callback row carries. / 交易回调每一行都带的模块类型。 */
    static final String TYPE = "交易回调";

    /** "No human": the system identity a callback is recorded under. / 「没有人」：回调记账所用的系统身份。 */
    static final long SYSTEM_USER_ID = 0L;

    /** Fills the columns the DTO declares mandatory when the call did not run on a request thread. */
    /** 请求线程之外调用时，给 DTO 声明为必填的那些列一个占位。 */
    private static final String ABSENT = "-";

    private final OperateLogCommonApi operateLogApi;

    public TradeCallbackAuditRecorder(OperateLogCommonApi operateLogApi) {
        this.operateLogApi = operateLogApi;
    }

    /**
     * Records one callback outcome. Never throws.
     *
     * 记下一次回调结果，永不抛异常。
     */
    public void record(String subType, String action, long bizId) {
        try {
            OperateLogCreateReqDTO reqDTO = new OperateLogCreateReqDTO();
            reqDTO.setTraceId(TracerUtils.getTraceId());
            reqDTO.setUserId(SYSTEM_USER_ID);
            reqDTO.setUserType(UserTypeEnum.ADMIN.getValue());
            reqDTO.setType(TYPE);
            reqDTO.setSubType(subType);
            reqDTO.setBizId(bizId);
            reqDTO.setAction(action);
            HttpServletRequest request = ServletUtils.getRequest();
            reqDTO.setRequestMethod(request == null ? ABSENT : request.getMethod());
            reqDTO.setRequestUrl(request == null ? ABSENT : request.getRequestURI());
            reqDTO.setUserIp(request == null ? ABSENT
                    : StrUtil.blankToDefault(ServletUtils.getClientIP(request), ABSENT));
            reqDTO.setUserAgent(request == null ? ABSENT
                    : StrUtil.blankToDefault(ServletUtils.getUserAgent(request), ABSENT));
            operateLogApi.createOperateLogAsync(reqDTO);
        } catch (RuntimeException failed) {
            log.warn("[record][交易回调审计行写入失败 type={} subType={} bizId={}]", TYPE, subType, bizId, failed);
        }
    }

}
