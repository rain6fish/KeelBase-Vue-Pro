package cn.iocoder.yudao.module.mobile.enums;

/**
 * Operate-log constants for the mobile module.
 * Kept in one place so the services do not carry ad-hoc literals.
 *
 * mobile 模块的操作日志常量，集中管理，避免 Service 里散落字面量。
 */
public interface LogRecordConstants {

    // ======================= MOBILE_MESSAGE 站内信 =======================

    String MOBILE_MESSAGE_TYPE = "MOBILE 站内信";
    String MOBILE_MESSAGE_MARK_READ_SUB_TYPE = "标记站内信已读";
    String MOBILE_MESSAGE_MARK_READ_SUCCESS = "把站内信标记为已读，全部={{#reqVO.all}}";

}
