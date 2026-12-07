package cn.iocoder.yudao.module.mobile.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * Mobile BFF error codes.
 * 移动 BFF 错误码。
 */
public interface ErrorCodeConstants {

    ErrorCode IDEMPOTENCY_KEY_MISSING = new ErrorCode(1_098_000_001, "Idempotency-Key 不能为空");
    ErrorCode IDEMPOTENCY_KEY_INVALID = new ErrorCode(1_098_000_002, "Idempotency-Key 格式不合法，应为 1-128 位字母、数字、点、下划线或短横线");
    ErrorCode IDEMPOTENCY_REQUEST_IN_PROGRESS = new ErrorCode(1_098_000_003, "同一 Idempotency-Key 的请求正在处理中，请稍后重试");
    ErrorCode IDEMPOTENCY_KEY_REUSED = new ErrorCode(1_098_000_004, "同一 Idempotency-Key 不能用于不同的审批请求");
    ErrorCode APPROVAL_ACTION_UNSUPPORTED = new ErrorCode(1_098_000_005, "不支持的审批动作");
    ErrorCode APPROVAL_ACTION_REASON_REQUIRED = new ErrorCode(1_098_000_006, "该审批动作必须填写理由");
    ErrorCode APPROVAL_ARGUMENT_INVALID = new ErrorCode(1_098_000_007, "审批请求参数不合法");
    ErrorCode APPROVAL_TASK_NOT_FOUND = new ErrorCode(1_098_000_008, "审批任务不存在或已被处理");
    ErrorCode MESSAGE_READ_TARGET_REQUIRED = new ErrorCode(1_098_000_009, "必须指定消息 ids 或 all=true");
    ErrorCode MESSAGE_READ_TARGET_INVALID = new ErrorCode(1_098_000_010, "ids 与 all=true 不能同时指定，且 ids 最多 200 条");
    ErrorCode MESSAGE_ID_INVALID = new ErrorCode(1_098_000_011, "消息编号不合法");
    ErrorCode ORG_KEYWORD_REQUIRED = new ErrorCode(1_098_000_012, "搜索关键词不能为空");
    ErrorCode ORG_KEYWORD_INVALID = new ErrorCode(1_098_000_013, "搜索关键词最长 50 个字符");

}
