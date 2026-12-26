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


    // ======================= IM_USER_FACE_ITEM 用户表情（自助） =======================
    // User face item (self-service)
    // 用户表情（自助）

    String IM_FACE_USER_ITEM_CREATE_SUB_TYPE = "创建用户表情";
    String IM_FACE_USER_ITEM_CREATE_SUCCESS = "创建了用户表情【{{#faceUserItemId}}】";
    String IM_FACE_USER_ITEM_SELF_DELETE_SUB_TYPE = "删除用户表情";
    String IM_FACE_USER_ITEM_SELF_DELETE_SUCCESS = "删除了用户表情【{{#id}}】";

    // ======================= IM_FRIEND 好友 =======================
    // Friend (self-service)
    // 好友（自助）

    String IM_FRIEND_TYPE = "IM 好友";
    String IM_FRIEND_UPDATE_SUB_TYPE = "更新好友";
    String IM_FRIEND_UPDATE_SUCCESS = "更新了好友【{{#reqVO.friendUserId}}】";
    String IM_FRIEND_DELETE_SUB_TYPE = "删除好友";
    String IM_FRIEND_DELETE_SUCCESS = "删除了好友【{{#friendUserId}}】";
    String IM_FRIEND_BLOCK_SUB_TYPE = "拉黑好友";
    String IM_FRIEND_BLOCK_SUCCESS = "拉黑了好友【{{#friendUserId}}】";
    String IM_FRIEND_UNBLOCK_SUB_TYPE = "取消拉黑好友";
    String IM_FRIEND_UNBLOCK_SUCCESS = "取消拉黑了好友【{{#friendUserId}}】";

    // ======================= IM_FRIEND_REQUEST 好友申请 =======================
    // Friend request (self-service)
    // 好友申请（自助）

    String IM_FRIEND_REQUEST_TYPE = "IM 好友申请";
    String IM_FRIEND_REQUEST_APPLY_SUB_TYPE = "申请添加好友";
    String IM_FRIEND_REQUEST_APPLY_SUCCESS = "申请添加好友【{{#friendRequestId}}】";
    String IM_FRIEND_REQUEST_AGREE_SUB_TYPE = "同意好友申请";
    String IM_FRIEND_REQUEST_AGREE_SUCCESS = "同意了好友申请【{{#requestId}}】";
    String IM_FRIEND_REQUEST_REFUSE_SUB_TYPE = "拒绝好友申请";
    String IM_FRIEND_REQUEST_REFUSE_SUCCESS = "拒绝了好友申请【{{#requestId}}】";

    // ======================= IM_GROUP 群（自助） =======================
    // Group (self-service)
    // 群（自助）

    String IM_GROUP_TYPE = "IM 群";
    String IM_GROUP_CREATE_SUB_TYPE = "创建群";
    String IM_GROUP_CREATE_SUCCESS = "创建了群【{{#groupId}}】";
    String IM_GROUP_UPDATE_SUB_TYPE = "更新群";
    String IM_GROUP_UPDATE_SUCCESS = "更新了群【{{#updateReqVO.id}}】";
    String IM_GROUP_SELF_DISSOLVE_SUB_TYPE = "解散群（群主）";
    String IM_GROUP_SELF_DISSOLVE_SUCCESS = "解散了群【{{#id}}】";
    String IM_GROUP_INVITE_SUB_TYPE = "邀请群成员";
    String IM_GROUP_INVITE_SUCCESS = "邀请群成员加入群【{{#inviteReqVO.groupId}}】";
    String IM_GROUP_QUIT_SUB_TYPE = "退出群";
    String IM_GROUP_QUIT_SUCCESS = "退出了群【{{#groupId}}】";
    String IM_GROUP_REMOVE_MEMBER_SUB_TYPE = "移除群成员";
    String IM_GROUP_REMOVE_MEMBER_SUCCESS = "移除了群【{{#removeReqVO.groupId}}】的成员";
    String IM_GROUP_ADD_ADMIN_SUB_TYPE = "添加群管理员";
    String IM_GROUP_ADD_ADMIN_SUCCESS = "添加了群【{{#reqVO.id}}】的管理员";
    String IM_GROUP_REMOVE_ADMIN_SUB_TYPE = "移除群管理员";
    String IM_GROUP_REMOVE_ADMIN_SUCCESS = "移除了群【{{#reqVO.id}}】的管理员";
    String IM_GROUP_TRANSFER_OWNER_SUB_TYPE = "转让群主";
    String IM_GROUP_TRANSFER_OWNER_SUCCESS = "转让了群【{{#transferReqVO.id}}】的群主";
    String IM_GROUP_PIN_MESSAGE_SUB_TYPE = "置顶群消息";
    String IM_GROUP_PIN_MESSAGE_SUCCESS = "置顶了群【{{#groupId}}】的消息";
    String IM_GROUP_UNPIN_MESSAGE_SUB_TYPE = "取消置顶群消息";
    String IM_GROUP_UNPIN_MESSAGE_SUCCESS = "取消置顶了群【{{#groupId}}】的消息";
    String IM_GROUP_MUTE_ALL_SUB_TYPE = "全员禁言";
    String IM_GROUP_MUTE_ALL_SUCCESS = "更新了群【{{#reqVO.id}}】的全员禁言";
    String IM_GROUP_MUTE_MEMBER_SUB_TYPE = "禁言群成员";
    String IM_GROUP_MUTE_MEMBER_SUCCESS = "禁言了群【{{#reqVO.id}}】的成员";
    String IM_GROUP_CANCEL_MUTE_MEMBER_SUB_TYPE = "取消禁言群成员";
    String IM_GROUP_CANCEL_MUTE_MEMBER_SUCCESS = "取消禁言了群【{{#reqVO.id}}】的成员";

    // ======================= IM_GROUP_MEMBER 群成员 =======================
    // Group member (self-service)
    // 群成员（自助）

    String IM_GROUP_MEMBER_TYPE = "IM 群成员";
    String IM_GROUP_MEMBER_UPDATE_SUB_TYPE = "更新群成员资料";
    String IM_GROUP_MEMBER_UPDATE_SUCCESS = "更新了群【{{#updateReqVO.groupId}}】的成员资料";

    // ======================= IM_GROUP_REQUEST 加群申请 =======================
    // Group join request (self-service)
    // 加群申请（自助）

    String IM_GROUP_REQUEST_TYPE = "IM 加群申请";
    String IM_GROUP_REQUEST_APPLY_SUB_TYPE = "申请加入群";
    String IM_GROUP_REQUEST_APPLY_SUCCESS = "申请加入群【{{#groupRequestId}}】";
    String IM_GROUP_REQUEST_AGREE_SUB_TYPE = "同意加群申请";
    String IM_GROUP_REQUEST_AGREE_SUCCESS = "同意了加群申请【{{#requestId}}】";
    String IM_GROUP_REQUEST_REFUSE_SUB_TYPE = "拒绝加群申请";
    String IM_GROUP_REQUEST_REFUSE_SUCCESS = "拒绝了加群申请【{{#requestId}}】";

    // ======================= IM_GROUP_MESSAGE 群消息 =======================
    // Group message (self-service)
    // 群消息（自助）

    String IM_GROUP_MESSAGE_TYPE = "IM 群消息";
    String IM_GROUP_MESSAGE_SEND_SUB_TYPE = "发送群消息";
    String IM_GROUP_MESSAGE_SEND_SUCCESS = "发送了群消息【{{#messageId}}】";
    String IM_GROUP_MESSAGE_READ_SUB_TYPE = "已读群消息";
    String IM_GROUP_MESSAGE_READ_SUCCESS = "将群【{{#groupId}}】的消息读至【{{#messageId}}】";
    String IM_GROUP_MESSAGE_RECALL_SUB_TYPE = "撤回群消息";
    String IM_GROUP_MESSAGE_RECALL_SUCCESS = "撤回了群消息【{{#messageId}}】";

    // ======================= IM_PRIVATE_MESSAGE 私聊消息 =======================
    // Private message (self-service)
    // 私聊消息（自助）

    String IM_PRIVATE_MESSAGE_TYPE = "IM 私聊消息";
    String IM_PRIVATE_MESSAGE_SEND_SUB_TYPE = "发送私聊消息";
    String IM_PRIVATE_MESSAGE_SEND_SUCCESS = "发送了私聊消息【{{#messageId}}】";
    String IM_PRIVATE_MESSAGE_READ_SUB_TYPE = "已读私聊消息";
    String IM_PRIVATE_MESSAGE_READ_SUCCESS = "将与用户【{{#receiverId}}】的消息读至【{{#messageId}}】";
    String IM_PRIVATE_MESSAGE_RECALL_SUB_TYPE = "撤回私聊消息";
    String IM_PRIVATE_MESSAGE_RECALL_SUCCESS = "撤回了私聊消息【{{#messageId}}】";

    // ======================= IM_RTC_CALL 音视频通话 =======================
    // RTC call (self-service)
    // 音视频通话（用户自助）

    String IM_RTC_CALL_TYPE = "IM 音视频通话";
    String IM_RTC_CALL_CREATE_SUB_TYPE = "发起通话";
    String IM_RTC_CALL_CREATE_SUCCESS = "发起了通话【{{#callId}}】";
    String IM_RTC_CALL_INVITE_SUB_TYPE = "邀请加入通话";
    String IM_RTC_CALL_INVITE_SUCCESS = "邀请用户加入通话【{{#callId}}】";
    String IM_RTC_CALL_JOIN_SUB_TYPE = "加入通话";
    String IM_RTC_CALL_JOIN_SUCCESS = "加入了通话【{{#callId}}】";
    String IM_RTC_CALL_ACCEPT_SUB_TYPE = "接听通话";
    String IM_RTC_CALL_ACCEPT_SUCCESS = "接听了通话【{{#callId}}】";
    String IM_RTC_CALL_REJECT_SUB_TYPE = "拒绝通话";
    String IM_RTC_CALL_REJECT_SUCCESS = "拒绝了通话【{{#callId}}】";
    String IM_RTC_CALL_CANCEL_SUB_TYPE = "取消通话";
    String IM_RTC_CALL_CANCEL_SUCCESS = "取消了通话【{{#callId}}】";
    String IM_RTC_CALL_LEAVE_SUB_TYPE = "离开通话";
    String IM_RTC_CALL_LEAVE_SUCCESS = "离开了通话【{{#callId}}】";
    String IM_RTC_CALL_NO_ANSWER_SUB_TYPE = "无应答检查";
    String IM_RTC_CALL_NO_ANSWER_SUCCESS = "检查了通话【{{#callId}}】的无应答";

    // ======================= IM_CHANNEL_MESSAGE 已读 =======================
    // Channel message read (self-service)
    // 频道消息已读（自助）

    String IM_CHANNEL_MESSAGE_READ_SUB_TYPE = "已读频道消息";
    String IM_CHANNEL_MESSAGE_READ_SUCCESS = "将频道【{{#channelId}}】的消息读至【{{#messageId}}】";

}
