package cn.iocoder.yudao.module.pms.enums;

/**
 * PMS operate log constants.
 * A single place for audit strings, so services do not carry ad-hoc literals.
 *
 * PMS 操作日志常量。
 * 集中管理审计文案，避免 Service 里散落字面量。
 *
 * @author 芋道源码
 */
public interface LogRecordConstants {

    // ======================= PMS_KNOWLEDGE_CONTENT_PERMISSION 知识内容协作权限 =======================

    String PMS_KNOWLEDGE_CONTENT_PERMISSION_TYPE = "PMS 知识内容协作权限";
    String PMS_KNOWLEDGE_CONTENT_PERMISSION_UPDATE_SUB_TYPE = "更新知识内容协作权限";
    String PMS_KNOWLEDGE_CONTENT_PERMISSION_UPDATE_SUCCESS = "更新了协作权限【{{#updateReqVO.id}}】：公开={{#updateReqVO.openStatus}}，协作者 {{#updateReqVO.members.size()}} 人";

}
