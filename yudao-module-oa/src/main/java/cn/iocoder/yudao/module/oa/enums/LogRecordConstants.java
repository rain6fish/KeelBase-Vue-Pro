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

}
