package cn.iocoder.yudao.module.oa.enums;

/**
 * OA operate log constants.
 * Keeping the strings in one place avoids ad-hoc literals scattered through the services.
 *
 * OA 操作日志常量。
 * 集中管理，减少 Service 里散落的字面量。
 *
 * @author 芋道源码
 */
public interface LogRecordConstants {

    // ======================= OA_FILE_PERMISSION 云盘共享权限 =======================

    String OA_FILE_PERMISSION_TYPE = "OA 云盘共享权限";
    String OA_FILE_PERMISSION_SAVE_SUB_TYPE = "保存文件共享权限";
    String OA_FILE_PERMISSION_SAVE_SUCCESS = "给 {{#reqVO.subjectType}}#{{#reqVO.subjectId}} 授予了节点【{{#reqVO.nodeId}}】的 {{#reqVO.level}} 级共享权限";
    String OA_FILE_PERMISSION_DELETE_SUB_TYPE = "取消文件共享权限";
    String OA_FILE_PERMISSION_DELETE_SUCCESS = "取消了文件共享权限【{{#id}}】";


    // ======================= OA_SEAL_APPLY 用印申请 =======================

    String OA_SEAL_APPLY_TYPE = "OA 用印申请";
    String OA_SEAL_APPLY_CREATE_SUB_TYPE = "创建用印申请";
    String OA_SEAL_APPLY_CREATE_SUCCESS = "创建了印章【{{#sealApply.sealName}}】的用印申请【{{#sealApply.no}}】";
    String OA_SEAL_APPLY_UPDATE_SUB_TYPE = "修改用印申请";
    String OA_SEAL_APPLY_UPDATE_SUCCESS = "修改了用印申请【{{#reqVO.id}}】";
    String OA_SEAL_APPLY_DELETE_SUB_TYPE = "删除用印申请";
    String OA_SEAL_APPLY_DELETE_SUCCESS = "删除了用印申请【{{#id}}】";
    String OA_SEAL_APPLY_SUBMIT_SUB_TYPE = "提交用印申请";
    String OA_SEAL_APPLY_SUBMIT_SUCCESS = "提交了用印申请【{{#id}}】的审批";
    String OA_SEAL_APPLY_CANCEL_SUB_TYPE = "撤销用印申请";
    String OA_SEAL_APPLY_CANCEL_SUCCESS = "撤销了用印申请【{{#id}}】";

    // ======================= OA_MAIL 邮件外发 =======================

    String OA_MAIL_TYPE = "OA 邮件";
    String OA_MAIL_SEND_SUB_TYPE = "发送邮件";
    String OA_MAIL_SEND_SUCCESS = "用邮箱账号【{{#reqVO.accountId}}】发送了 {{#reqVO.recipients != null ? #reqVO.recipients.size() : 0}} 位收件人的邮件";
}
