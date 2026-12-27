// SPDX-License-Identifier: Apache-2.0
package cn.iocoder.yudao.server.keelbase;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The assistant panel's read-only tool calls, for the caller's own session.
 *
 * <p>Same permission and same ownership rule as reading that session's messages: a caller who may see
 * what they asked and what the assistant answered may also see what it read. The session id is the
 * module's; the rows are the audit chain's, narrowed in {@link AssistantToolCallService}.
 *
 * <p><b>Both inputs are checked, not only optional.</b> `sessionId` is required and must be a positive
 * number; `limit` is clamped to a positive bounded page. A malformed id is a real 400 in the host's
 * envelope — the parameter is the caller's input, and an accepted-but-ignored value would answer a
 * list that looks filtered and is not.
 *
 * 助手面板用的只读工具调用，范围是调用方**自己的**会话。
 *
 * <p>与读那条会话的消息同一道权限、同一条归属规则：能看见自己问了什么、助手答了什么的人，也能看见它读了什么。
 * 会话号是模块的；行来自审计链，在 {@link AssistantToolCallService} 里收窄。
 *
 * <p><b>两个入参都校验，不只是「可选」。</b>`sessionId` 必填且必须是正数；`limit` 被钳到正的、有界的一页。
 * 畸形的 id 得到真 400、走宿主信封 —— 这个参数是调用方的输入，而一个**被接受却没被施加**的值会答出一份
 * 看着像筛过、其实没有的列表。
 */
@RestController
public class AssistantToolCallController {

    private final AssistantToolCallService calls;

    public AssistantToolCallController(AssistantToolCallService calls) {
        this.calls = calls;
    }

    @GetMapping("/admin-api/keelbase/assistant/tool-calls")
    @PreAuthorize("@ss.hasPermission('ai1:session:my')")
    public CommonResult<List<AssistantToolCallService.ReadCall>> toolCalls(
            @RequestParam("sessionId") Long sessionId,
            @RequestParam(value = "limit", required = false, defaultValue = "10") Integer limit) {
        if (sessionId == null || sessionId <= 0) {
            throw badRequest("sessionId 必须是正整数");
        }
        Long caller = SecurityFrameworkUtils.getLoginUserId();
        if (caller == null) {
            throw new ServiceException(GlobalErrorCodeConstants.UNAUTHORIZED.getCode(), "未登录");
        }
        return CommonResult.success(calls.listReadCalls(caller, sessionId, limit));
    }

    private static ServiceException badRequest(String message) {
        return new ServiceException(GlobalErrorCodeConstants.BAD_REQUEST.getCode(), message);
    }
}
