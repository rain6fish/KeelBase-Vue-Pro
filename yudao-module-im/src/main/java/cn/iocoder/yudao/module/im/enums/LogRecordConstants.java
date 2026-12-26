package cn.iocoder.yudao.module.im.enums;

/**
 * IM 操作日志枚举
 * 目的：统一管理，也减少 Service 里各种“复杂”字符串
 */
public interface LogRecordConstants {

    // ======================= IM_CHANNEL 频道 =======================

    String IM_CHANNEL_TYPE = "IM 频道";
    String IM_CHANNEL_CREATE_SUB_TYPE = "新增频道";
    String IM_CHANNEL_CREATE_SUCCESS = "新增了频道【{{#channelId}}】";
    String IM_CHANNEL_UPDATE_SUB_TYPE = "修改频道";
    String IM_CHANNEL_UPDATE_SUCCESS = "修改了频道【{{#updateReqVO.id}}】";
    String IM_CHANNEL_DELETE_SUB_TYPE = "删除频道";
    String IM_CHANNEL_DELETE_SUCCESS = "删除了频道【{{#id}}】";

    // ======================= IM_CHANNEL_MATERIAL 频道素材 =======================

    String IM_CHANNEL_MATERIAL_TYPE = "IM 频道素材";
    String IM_CHANNEL_MATERIAL_CREATE_SUB_TYPE = "新增素材";
    String IM_CHANNEL_MATERIAL_CREATE_SUCCESS = "新增了频道素材【{{#materialId}}】";
    String IM_CHANNEL_MATERIAL_UPDATE_SUB_TYPE = "修改素材";
    String IM_CHANNEL_MATERIAL_UPDATE_SUCCESS = "修改了频道素材【{{#updateReqVO.id}}】";
    String IM_CHANNEL_MATERIAL_DELETE_SUB_TYPE = "删除素材";
    String IM_CHANNEL_MATERIAL_DELETE_SUCCESS = "删除了频道素材【{{#id}}】";

    // ======================= IM_FACE_PACK 表情包 =======================

    String IM_FACE_PACK_TYPE = "IM 表情包";
    String IM_FACE_PACK_CREATE_SUB_TYPE = "新增表情包";
    String IM_FACE_PACK_CREATE_SUCCESS = "新增了表情包【{{#facePackId}}】";
    String IM_FACE_PACK_UPDATE_SUB_TYPE = "修改表情包";
    String IM_FACE_PACK_UPDATE_SUCCESS = "修改了表情包【{{#updateReqVO.id}}】";
    String IM_FACE_PACK_DELETE_SUB_TYPE = "删除表情包";
    String IM_FACE_PACK_DELETE_SUCCESS = "删除了表情包【{{#id}}】";
    String IM_FACE_PACK_DELETE_LIST_SUB_TYPE = "批量删除表情包";
    String IM_FACE_PACK_DELETE_LIST_SUCCESS = "批量删除了 {{#deleteCount}} 个表情包";

    // ======================= IM_FACE_PACK_ITEM 表情包元素 =======================

    String IM_FACE_PACK_ITEM_TYPE = "IM 表情";
    String IM_FACE_PACK_ITEM_CREATE_SUB_TYPE = "新增表情";
    String IM_FACE_PACK_ITEM_CREATE_SUCCESS = "新增了表情【{{#facePackItemId}}】";
    String IM_FACE_PACK_ITEM_UPDATE_SUB_TYPE = "修改表情";
    String IM_FACE_PACK_ITEM_UPDATE_SUCCESS = "修改了表情【{{#updateReqVO.id}}】";
    String IM_FACE_PACK_ITEM_DELETE_SUB_TYPE = "删除表情";
    String IM_FACE_PACK_ITEM_DELETE_SUCCESS = "删除了表情【{{#id}}】";
    String IM_FACE_PACK_ITEM_DELETE_LIST_SUB_TYPE = "批量删除表情";
    String IM_FACE_PACK_ITEM_DELETE_LIST_SUCCESS = "批量删除了 {{#deleteCount}} 个表情";

    // ======================= IM_FACE_USER_ITEM 用户表情 =======================

    String IM_FACE_USER_ITEM_TYPE = "IM 用户表情";
    String IM_FACE_USER_ITEM_DELETE_SUB_TYPE = "删除用户表情";
    String IM_FACE_USER_ITEM_DELETE_SUCCESS = "删除了用户表情【{{#id}}】";

    // ======================= IM_GROUP 群管理 =======================

    String IM_GROUP_MANAGER_TYPE = "IM 群管理";
    String IM_GROUP_BAN_SUB_TYPE = "封禁群";
    String IM_GROUP_BAN_SUCCESS = "封禁了群【{{#banReqVO.id}}】";
    String IM_GROUP_UNBAN_SUB_TYPE = "解封群";
    String IM_GROUP_UNBAN_SUCCESS = "解封了群【{{#id}}】";
    String IM_GROUP_DISSOLVE_SUB_TYPE = "解散群";
    String IM_GROUP_DISSOLVE_SUCCESS = "解散了群【{{#id}}】";

    // ======================= IM_CHANNEL_MESSAGE 频道消息 =======================

    String IM_CHANNEL_MESSAGE_TYPE = "IM 频道消息";
    String IM_CHANNEL_MESSAGE_SEND_SUB_TYPE = "立即推送频道消息";
    String IM_CHANNEL_MESSAGE_SEND_SUCCESS = "推送了频道消息【{{#channelMessageId}}】";
    String IM_CHANNEL_MESSAGE_DELETE_SUB_TYPE = "删除频道消息";
    String IM_CHANNEL_MESSAGE_DELETE_SUCCESS = "删除了频道消息【{{#id}}】";

    // ======================= IM_SENSITIVE_WORD 敏感词 =======================

    String IM_SENSITIVE_WORD_TYPE = "IM 敏感词";
    String IM_SENSITIVE_WORD_CREATE_SUB_TYPE = "新增敏感词";
    String IM_SENSITIVE_WORD_CREATE_SUCCESS = "新增了敏感词【{{#wordId}}】";
    String IM_SENSITIVE_WORD_UPDATE_SUB_TYPE = "修改敏感词";
    String IM_SENSITIVE_WORD_UPDATE_SUCCESS = "修改了敏感词【{{#updateReqVO.id}}】";
    String IM_SENSITIVE_WORD_DELETE_SUB_TYPE = "删除敏感词";
    String IM_SENSITIVE_WORD_DELETE_SUCCESS = "删除了敏感词【{{#id}}】";
    String IM_SENSITIVE_WORD_DELETE_LIST_SUB_TYPE = "批量删除敏感词";
    String IM_SENSITIVE_WORD_DELETE_LIST_SUCCESS = "批量删除了 {{#deleteCount}} 个敏感词";

}
