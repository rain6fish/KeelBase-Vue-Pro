package cn.iocoder.yudao.module.mp.enums;

/**
 * 微信公众号操作日志枚举
 * 目的：统一管理，也减少 Service 里各种“复杂”字符串
 */
public interface LogRecordConstants {

    // ======================= MP_ACCOUNT 公众号账号 =======================

    String MP_ACCOUNT_TYPE = "公众号账号";
    String MP_ACCOUNT_CREATE_SUB_TYPE = "创建公众号账号";
    String MP_ACCOUNT_CREATE_SUCCESS = "创建了公众号账号【{{#accountId}}】";
    String MP_ACCOUNT_UPDATE_SUB_TYPE = "更新公众号账号";
    String MP_ACCOUNT_UPDATE_SUCCESS = "更新了公众号账号【{{#updateReqVO.id}}】";
    String MP_ACCOUNT_DELETE_SUB_TYPE = "删除公众号账号";
    String MP_ACCOUNT_DELETE_SUCCESS = "删除了公众号账号【{{#id}}】";
    String MP_ACCOUNT_QR_CODE_SUB_TYPE = "生成公众号二维码";
    String MP_ACCOUNT_QR_CODE_SUCCESS = "生成公众号账号【{{#id}}】的二维码";
    String MP_ACCOUNT_CLEAR_QUOTA_SUB_TYPE = "清空公众号接口配额";
    String MP_ACCOUNT_CLEAR_QUOTA_SUCCESS = "清空了公众号账号【{{#id}}】的接口配额";

    // ======================= MP_MATERIAL 素材 =======================

    String MP_MATERIAL_TYPE = "公众号素材";
    String MP_MATERIAL_UPLOAD_TEMPORARY_SUB_TYPE = "上传临时素材";
    String MP_MATERIAL_UPLOAD_TEMPORARY_SUCCESS = "上传了临时素材【{{#materialId}}】";
    String MP_MATERIAL_UPLOAD_PERMANENT_SUB_TYPE = "上传永久素材";
    String MP_MATERIAL_UPLOAD_PERMANENT_SUCCESS = "上传了永久素材【{{#materialId}}】";
    String MP_MATERIAL_DELETE_SUB_TYPE = "删除永久素材";
    String MP_MATERIAL_DELETE_SUCCESS = "删除了永久素材【{{#id}}】";
    String MP_MATERIAL_UPLOAD_NEWS_IMAGE_SUB_TYPE = "上传图文素材图片";
    String MP_MATERIAL_UPLOAD_NEWS_IMAGE_SUCCESS = "上传了图文素材图片";

    // ======================= MP_MENU 菜单 =======================

    String MP_MENU_TYPE = "公众号菜单";
    String MP_MENU_SAVE_SUB_TYPE = "保存公众号菜单";
    String MP_MENU_SAVE_SUCCESS = "保存了公众号账号【{{#createReqVO.accountId}}】的菜单";
    String MP_MENU_DELETE_SUB_TYPE = "删除公众号菜单";
    String MP_MENU_DELETE_SUCCESS = "删除了公众号账号【{{#accountId}}】的菜单";

    // ======================= MP_AUTO_REPLY 自动回复 =======================

    String MP_AUTO_REPLY_TYPE = "公众号自动回复";
    String MP_AUTO_REPLY_CREATE_SUB_TYPE = "创建自动回复";
    String MP_AUTO_REPLY_CREATE_SUCCESS = "创建了自动回复【{{#autoReplyId}}】";
    String MP_AUTO_REPLY_UPDATE_SUB_TYPE = "更新自动回复";
    String MP_AUTO_REPLY_UPDATE_SUCCESS = "更新了自动回复【{{#updateReqVO.id}}】";
    String MP_AUTO_REPLY_DELETE_SUB_TYPE = "删除自动回复";
    String MP_AUTO_REPLY_DELETE_SUCCESS = "删除了自动回复【{{#id}}】";

    // ======================= MP_MESSAGE 客服消息 =======================

    String MP_MESSAGE_TYPE = "公众号客服消息";
    String MP_MESSAGE_SEND_SUB_TYPE = "发送客服消息";
    String MP_MESSAGE_SEND_SUCCESS = "发送了客服消息【{{#messageId}}】";

    // ======================= MP_MESSAGE_TEMPLATE 模板消息 =======================

    String MP_MESSAGE_TEMPLATE_TYPE = "公众号模板消息";
    String MP_MESSAGE_TEMPLATE_DELETE_SUB_TYPE = "删除模板消息";
    String MP_MESSAGE_TEMPLATE_DELETE_SUCCESS = "删除了模板消息【{{#id}}】";
    String MP_MESSAGE_TEMPLATE_SYNC_SUB_TYPE = "同步模板消息";
    String MP_MESSAGE_TEMPLATE_SYNC_SUCCESS = "同步了公众号账号【{{#accountId}}】的模板消息";
    String MP_MESSAGE_TEMPLATE_SEND_SUB_TYPE = "发送模板消息";
    String MP_MESSAGE_TEMPLATE_SEND_SUCCESS = "向用户【{{#sendReqVO.userId}}】发送了模板消息【{{#sendReqVO.id}}】";

    // ======================= MP_TAG 标签 =======================

    String MP_TAG_TYPE = "公众号标签";
    String MP_TAG_CREATE_SUB_TYPE = "创建标签";
    String MP_TAG_CREATE_SUCCESS = "创建了标签【{{#tagId}}】";
    String MP_TAG_UPDATE_SUB_TYPE = "更新标签";
    String MP_TAG_UPDATE_SUCCESS = "更新了标签【{{#updateReqVO.id}}】";
    String MP_TAG_DELETE_SUB_TYPE = "删除标签";
    String MP_TAG_DELETE_SUCCESS = "删除了标签【{{#id}}】";
    String MP_TAG_SYNC_SUB_TYPE = "同步标签";
    String MP_TAG_SYNC_SUCCESS = "同步了公众号账号【{{#accountId}}】的标签";

    // ======================= MP_USER 公众号用户 =======================

    String MP_USER_TYPE = "公众号用户";
    String MP_USER_UPDATE_SUB_TYPE = "更新公众号用户";
    String MP_USER_UPDATE_SUCCESS = "更新了公众号用户【{{#updateReqVO.id}}】";
    String MP_USER_SYNC_SUB_TYPE = "同步公众号用户";
    String MP_USER_SYNC_SUCCESS = "同步了公众号账号【{{#accountId}}】的用户";

}
