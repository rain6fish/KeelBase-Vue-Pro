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

    // ======================= OA_SEAL 印章台账 =======================

    String OA_SEAL_TYPE = "OA 印章";
    String OA_SEAL_CREATE_SUB_TYPE = "登记印章";
    String OA_SEAL_CREATE_SUCCESS = "登记了印章【{{#seal.name}}】，编号为【{{#seal.no}}】";
    String OA_SEAL_UPDATE_SUB_TYPE = "更新印章";
    String OA_SEAL_UPDATE_SUCCESS = "更新了印章【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String OA_SEAL_DELETE_SUB_TYPE = "删除印章";
    String OA_SEAL_DELETE_SUCCESS = "删除了印章【{{#id}}】";

    // ======================= OA_REIMBURSEMENT 报销申请 =======================

    String OA_REIMBURSEMENT_TYPE = "OA 报销申请";
    String OA_REIMBURSEMENT_CREATE_SUB_TYPE = "创建报销申请";
    String OA_REIMBURSEMENT_CREATE_SUCCESS = "创建了报销申请【{{#reimbursement.title}}】，金额 {{#reimbursement.totalPrice}}";
    String OA_REIMBURSEMENT_UPDATE_SUB_TYPE = "修改报销申请";
    String OA_REIMBURSEMENT_UPDATE_SUCCESS = "修改了报销申请【{{#saveReqVO.title}}】";
    String OA_REIMBURSEMENT_SUBMIT_SUB_TYPE = "提交报销申请";
    String OA_REIMBURSEMENT_SUBMIT_SUCCESS = "提交了报销申请【{{#submitReqVO.id}}】的审批";

    // ======================= OA_ATTENDANCE 考勤 =======================

    String OA_ATTENDANCE_TYPE = "OA 考勤";
    String OA_ATTENDANCE_UPDATE_SUB_TYPE = "修改考勤记录";
    String OA_ATTENDANCE_UPDATE_SUCCESS = "把考勤记录【{{#updateReqVO.id}}】的状态改为 {{#updateReqVO.status}}";
    String OA_ATTENDANCE_DELETE_SUB_TYPE = "删除考勤记录";
    String OA_ATTENDANCE_DELETE_SUCCESS = "删除了考勤记录【{{#id}}】";

    // ======================= OA_CONTACT 外部联系人 =======================

    String OA_CONTACT_TYPE = "OA 外部联系人";
    String OA_CONTACT_CREATE_SUB_TYPE = "创建外部联系人";
    String OA_CONTACT_CREATE_SUCCESS = "创建了外部联系人【{{#contact.name}}】（编号 {{#contact.id}}）";
    String OA_CONTACT_UPDATE_SUB_TYPE = "修改外部联系人";
    String OA_CONTACT_UPDATE_SUCCESS = "修改了外部联系人【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String OA_CONTACT_DELETE_SUB_TYPE = "删除外部联系人";
    String OA_CONTACT_DELETE_SUCCESS = "删除了外部联系人【{{#id}}】";
    String OA_CONTACT_DELETE_RECEIVED_SUB_TYPE = "移除收到的联系人";
    String OA_CONTACT_DELETE_RECEIVED_SUCCESS = "移除了收到的联系人【{{#contactId}}】";
    String OA_CONTACT_SHARE_SUB_TYPE = "共享外部联系人";
    String OA_CONTACT_SHARE_SUCCESS = "把联系人【{{#contactId}}】共享给 {{#userIds.size()}} 位同事";
    String OA_CONTACT_HANDLE_SUB_TYPE = "处理共享联系人";
    String OA_CONTACT_HANDLE_SUCCESS = "处理了共享联系人【{{#contactId}}】，分类={{#categoryId}}";

    // ======================= OA_CONTACT_CATEGORY 联系人分类 =======================

    String OA_CONTACT_CATEGORY_TYPE = "OA 联系人分类";
    String OA_CONTACT_CATEGORY_CREATE_SUB_TYPE = "创建联系人分类";
    String OA_CONTACT_CATEGORY_CREATE_SUCCESS = "创建了联系人分类【{{#category.name}}】（编号 {{#category.id}}）";
    String OA_CONTACT_CATEGORY_UPDATE_SUB_TYPE = "修改联系人分类";
    String OA_CONTACT_CATEGORY_UPDATE_SUCCESS = "修改了联系人分类【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String OA_CONTACT_CATEGORY_DELETE_SUB_TYPE = "删除联系人分类";
    String OA_CONTACT_CATEGORY_DELETE_SUCCESS = "删除了联系人分类【{{#id}}】";

    // ======================= OA_MAIL 邮件外发 =======================

    String OA_MAIL_TYPE = "OA 邮件";
    String OA_MAIL_SEND_SUB_TYPE = "发送邮件";
    String OA_MAIL_SEND_SUCCESS = "用邮箱账号【{{#reqVO.accountId}}】发送了 {{#reqVO.recipients != null ? #reqVO.recipients.size() : 0}} 位收件人的邮件";

    // ======================= OA_MAIL_ACCOUNT 企业邮箱账号 =======================

    String OA_MAIL_ACCOUNT_TYPE = "OA 企业邮箱账号";
    String OA_MAIL_ACCOUNT_CREATE_SUB_TYPE = "绑定企业邮箱账号";
    String OA_MAIL_ACCOUNT_CREATE_SUCCESS = "绑定了邮箱账号【{{#reqVO.mail}}】，服务配置【{{#reqVO.providerId}}】";
    String OA_MAIL_ACCOUNT_UPDATE_SUB_TYPE = "更新企业邮箱账号";
    String OA_MAIL_ACCOUNT_UPDATE_SUCCESS = "更新了邮箱账号【{{#reqVO.mail}}】的配置，默认账号={{#reqVO.defaultStatus}}，状态={{#reqVO.status}}";
    String OA_MAIL_ACCOUNT_DELETE_SUB_TYPE = "移除企业邮箱账号绑定";
    String OA_MAIL_ACCOUNT_DELETE_SUCCESS = "移除了邮箱账号绑定【{{#id}}】";

    // ======================= OA_ANNOUNCEMENT 公告 =======================

    String OA_ANNOUNCEMENT_TYPE = "OA 公告";
    String OA_ANNOUNCEMENT_CREATE_SUB_TYPE = "创建公告";
    String OA_ANNOUNCEMENT_CREATE_SUCCESS = "创建了公告【{{#createReqVO.title}}】，优先级={{#createReqVO.priority}}，置顶={{#createReqVO.top}}，接收人 {{#receiverCount}} 人";
    String OA_ANNOUNCEMENT_UPDATE_SUB_TYPE = "更新公告";
    String OA_ANNOUNCEMENT_UPDATE_SUCCESS = "更新了公告【{{#updateReqVO.id}}】的标题为【{{#updateReqVO.title}}】，优先级={{#updateReqVO.priority}}，置顶={{#updateReqVO.top}}";
    String OA_ANNOUNCEMENT_DELETE_SUB_TYPE = "删除公告";
    String OA_ANNOUNCEMENT_DELETE_SUCCESS = "删除了已发布的公告【{{#id}}】";

    // ======================= OA_LEAVE 请假申请 =======================

    String OA_LEAVE_APPLY_TYPE = "OA 请假申请";
    String OA_LEAVE_APPLY_CREATE_SUB_TYPE = "创建请假申请";
    String OA_LEAVE_APPLY_CREATE_SUCCESS = "创建了请假申请【{{#apply.id}}】，请假类型={{#apply.type}}，天数={{#apply.days}}";
    String OA_LEAVE_APPLY_UPDATE_SUB_TYPE = "修改请假申请";
    String OA_LEAVE_APPLY_UPDATE_SUCCESS = "修改了请假申请【{{#saveReqVO.id}}】，请假类型={{#saveReqVO.type}}";
    String OA_LEAVE_APPLY_SUBMIT_SUB_TYPE = "提交请假申请";
    String OA_LEAVE_APPLY_SUBMIT_SUCCESS = "提交了请假申请【{{#submitReqVO.id}}】的审批";

    // ======================= OA_OVERTIME 加班申请 =======================

    String OA_OVERTIME_APPLY_TYPE = "OA 加班申请";
    String OA_OVERTIME_APPLY_CREATE_SUB_TYPE = "创建加班申请";
    String OA_OVERTIME_APPLY_CREATE_SUCCESS = "创建了加班申请【{{#apply.id}}】，加班类型={{#apply.type}}，天数={{#apply.days}}";
    String OA_OVERTIME_APPLY_UPDATE_SUB_TYPE = "修改加班申请";
    String OA_OVERTIME_APPLY_UPDATE_SUCCESS = "修改了加班申请【{{#saveReqVO.id}}】，加班类型={{#saveReqVO.type}}";
    String OA_OVERTIME_APPLY_SUBMIT_SUB_TYPE = "提交加班申请";
    String OA_OVERTIME_APPLY_SUBMIT_SUCCESS = "提交了加班申请【{{#submitReqVO.id}}】的审批";

    // ======================= OA_REGULAR 转正申请 =======================

    String OA_REGULAR_APPLY_TYPE = "OA 转正申请";
    String OA_REGULAR_APPLY_CREATE_SUB_TYPE = "创建转正申请";
    String OA_REGULAR_APPLY_CREATE_SUCCESS = "创建了转正申请【{{#apply.id}}】，天数={{#apply.days}}";
    String OA_REGULAR_APPLY_UPDATE_SUB_TYPE = "修改转正申请";
    String OA_REGULAR_APPLY_UPDATE_SUCCESS = "修改了转正申请【{{#saveReqVO.id}}】";
    String OA_REGULAR_APPLY_SUBMIT_SUB_TYPE = "提交转正申请";
    String OA_REGULAR_APPLY_SUBMIT_SUCCESS = "提交了转正申请【{{#submitReqVO.id}}】的审批";

    // ======================= OA_RESIGN 离职申请 =======================

    String OA_RESIGN_APPLY_TYPE = "OA 离职申请";
    String OA_RESIGN_APPLY_CREATE_SUB_TYPE = "创建离职申请";
    String OA_RESIGN_APPLY_CREATE_SUCCESS = "创建了离职申请【{{#apply.id}}】，交接人={{#apply.handoverUserId}}";
    String OA_RESIGN_APPLY_UPDATE_SUB_TYPE = "修改离职申请";
    String OA_RESIGN_APPLY_UPDATE_SUCCESS = "修改了离职申请【{{#saveReqVO.id}}】，交接人={{#saveReqVO.handoverUserId}}";
    String OA_RESIGN_APPLY_SUBMIT_SUB_TYPE = "提交离职申请";
    String OA_RESIGN_APPLY_SUBMIT_SUCCESS = "提交了离职申请【{{#submitReqVO.id}}】的审批";

    // ======================= OA_SUPPLY 用品领用申请 =======================

    String OA_SUPPLY_APPLY_TYPE = "OA 用品领用申请";
    String OA_SUPPLY_APPLY_CREATE_SUB_TYPE = "创建用品领用申请";
    String OA_SUPPLY_APPLY_CREATE_SUCCESS = "创建了用品领用申请【{{#apply.no}}】（编号 {{#apply.id}}），领用 {{#createReqVO.items != null ? #createReqVO.items.size() : 0}} 种物品";
    String OA_SUPPLY_APPLY_UPDATE_SUB_TYPE = "修改用品领用申请";
    String OA_SUPPLY_APPLY_UPDATE_SUCCESS = "修改了用品领用申请【{{#updateReqVO.id}}】，领用 {{#updateReqVO.items != null ? #updateReqVO.items.size() : 0}} 种物品";
    String OA_SUPPLY_APPLY_DELETE_SUB_TYPE = "删除用品领用申请";
    String OA_SUPPLY_APPLY_DELETE_SUCCESS = "删除了用品领用申请【{{#id}}】";
    String OA_SUPPLY_APPLY_SUBMIT_SUB_TYPE = "提交用品领用申请";
    String OA_SUPPLY_APPLY_SUBMIT_SUCCESS = "提交了用品领用申请【{{#id}}】的审批";
    String OA_SUPPLY_APPLY_CANCEL_SUB_TYPE = "撤回用品领用申请";
    String OA_SUPPLY_APPLY_CANCEL_SUCCESS = "撤回了用品领用申请【{{#id}}】的审批";

    // ======================= OA_TRAVEL 出差申请 =======================

    String OA_TRAVEL_APPLY_TYPE = "OA 出差申请";
    String OA_TRAVEL_APPLY_CREATE_SUB_TYPE = "创建出差申请";
    String OA_TRAVEL_APPLY_CREATE_SUCCESS = "创建了出差申请【{{#record.no}}】（编号 {{#record.id}}），天数={{#record.days}}";
    String OA_TRAVEL_APPLY_UPDATE_SUB_TYPE = "修改出差申请";
    String OA_TRAVEL_APPLY_UPDATE_SUCCESS = "修改了出差申请【{{#reqVO.id}}】";
    String OA_TRAVEL_APPLY_DELETE_SUB_TYPE = "删除出差申请";
    String OA_TRAVEL_APPLY_DELETE_SUCCESS = "删除了出差申请【{{#id}}】";
    String OA_TRAVEL_APPLY_SUBMIT_SUB_TYPE = "提交出差申请";
    String OA_TRAVEL_APPLY_SUBMIT_SUCCESS = "提交了出差申请【{{#submitReqVO.id}}】的审批";
    String OA_TRAVEL_APPLY_CANCEL_SUB_TYPE = "撤回出差申请";
    String OA_TRAVEL_APPLY_CANCEL_SUCCESS = "撤回了出差申请【{{#id}}】的审批";

    // ======================= OA_TRAVEL_REIMBURSEMENT 出差报销 =======================

    String OA_TRAVEL_REIMBURSEMENT_TYPE = "OA 出差报销";
    String OA_TRAVEL_REIMBURSEMENT_CREATE_SUB_TYPE = "创建出差报销";
    String OA_TRAVEL_REIMBURSEMENT_CREATE_SUCCESS = "创建了出差报销【{{#record.no}}】（编号 {{#record.id}}），金额={{#record.totalPrice}}，明细 {{#record.items != null ? #record.items.size() : 0}} 条";
    String OA_TRAVEL_REIMBURSEMENT_UPDATE_SUB_TYPE = "修改出差报销";
    String OA_TRAVEL_REIMBURSEMENT_UPDATE_SUCCESS = "修改了出差报销【{{#reqVO.id}}】，明细 {{#reqVO.items != null ? #reqVO.items.size() : 0}} 条";
    String OA_TRAVEL_REIMBURSEMENT_DELETE_SUB_TYPE = "删除出差报销";
    String OA_TRAVEL_REIMBURSEMENT_DELETE_SUCCESS = "删除了出差报销【{{#id}}】";
    String OA_TRAVEL_REIMBURSEMENT_SUBMIT_SUB_TYPE = "提交出差报销";
    String OA_TRAVEL_REIMBURSEMENT_SUBMIT_SUCCESS = "提交了出差报销【{{#submitReqVO.id}}】的审批";
    String OA_TRAVEL_REIMBURSEMENT_CANCEL_SUB_TYPE = "撤回出差报销";
    String OA_TRAVEL_REIMBURSEMENT_CANCEL_SUCCESS = "撤回了出差报销【{{#id}}】的审批";

    // ======================= OA_VEHICLE_APPLY 用车申请 =======================

    String OA_VEHICLE_APPLY_TYPE = "OA 用车申请";
    String OA_VEHICLE_APPLY_CREATE_SUB_TYPE = "创建用车申请";
    String OA_VEHICLE_APPLY_CREATE_SUCCESS = "创建了用车申请【{{#apply.no}}】（编号 {{#apply.id}}），车辆【{{#apply.vehicleNo}}】";
    String OA_VEHICLE_APPLY_UPDATE_SUB_TYPE = "修改用车申请";
    String OA_VEHICLE_APPLY_UPDATE_SUCCESS = "修改了用车申请【{{#updateReqVO.id}}】";
    String OA_VEHICLE_APPLY_DELETE_SUB_TYPE = "删除用车申请";
    String OA_VEHICLE_APPLY_DELETE_SUCCESS = "删除了用车申请【{{#id}}】";
    String OA_VEHICLE_APPLY_SUBMIT_SUB_TYPE = "提交用车申请";
    String OA_VEHICLE_APPLY_SUBMIT_SUCCESS = "提交了用车申请【{{#id}}】的审批";
    String OA_VEHICLE_APPLY_CANCEL_SUB_TYPE = "撤回用车申请";
    String OA_VEHICLE_APPLY_CANCEL_SUCCESS = "撤回了用车申请【{{#id}}】的审批";

    // ======================= OA_VEHICLE_RETURN 用车归还 =======================

    String OA_VEHICLE_RETURN_TYPE = "OA 用车归还";
    String OA_VEHICLE_RETURN_CREATE_SUB_TYPE = "创建用车归还";
    String OA_VEHICLE_RETURN_CREATE_SUCCESS = "创建了用车归还【{{#vehicleReturn.no}}】（编号 {{#vehicleReturn.id}}），关联用车申请 {{#vehicleReturn.applyId}}";
    String OA_VEHICLE_RETURN_UPDATE_SUB_TYPE = "修改用车归还";
    String OA_VEHICLE_RETURN_UPDATE_SUCCESS = "修改了用车归还【{{#updateReqVO.id}}】";
    String OA_VEHICLE_RETURN_DELETE_SUB_TYPE = "删除用车归还";
    String OA_VEHICLE_RETURN_DELETE_SUCCESS = "删除了用车归还【{{#id}}】";
    String OA_VEHICLE_RETURN_SUBMIT_SUB_TYPE = "提交用车归还";
    String OA_VEHICLE_RETURN_SUBMIT_SUCCESS = "提交了用车归还【{{#id}}】的审批";
    String OA_VEHICLE_RETURN_CANCEL_SUB_TYPE = "撤回用车归还";
    String OA_VEHICLE_RETURN_CANCEL_SUCCESS = "撤回了用车归还【{{#id}}】的审批";

    // ======================= OA_NOTE 笔记 =======================

    String OA_NOTE_TYPE = "OA 笔记";
    String OA_NOTE_CREATE_SUB_TYPE = "创建笔记";
    String OA_NOTE_CREATE_SUCCESS = "创建了笔记【{{#createReqVO.title}}】，目录【{{#createReqVO.categoryId}}】，重要程度={{#createReqVO.priority}}";
    String OA_NOTE_UPDATE_SUB_TYPE = "更新笔记";
    String OA_NOTE_UPDATE_SUCCESS = "更新了笔记【{{#updateReqVO.id}}】的标题为【{{#updateReqVO.title}}】";
    String OA_NOTE_SHARE_SUB_TYPE = "更新笔记分享";
    String OA_NOTE_SHARE_SUCCESS = "更新了笔记【{{#id}}】的分享，接收人 {{#receiverCount}} 人";
    String OA_NOTE_DELETE_SUB_TYPE = "删除笔记";
    String OA_NOTE_DELETE_SUCCESS = "删除了笔记【{{#id}}】";

    // ======================= OA_NOTE_CATEGORY 笔记目录 =======================

    String OA_NOTE_CATEGORY_TYPE = "OA 笔记目录";
    String OA_NOTE_CATEGORY_CREATE_SUB_TYPE = "创建笔记目录";
    String OA_NOTE_CATEGORY_CREATE_SUCCESS = "创建了笔记目录【{{#createReqVO.name}}】";
    String OA_NOTE_CATEGORY_UPDATE_SUB_TYPE = "更新笔记目录";
    String OA_NOTE_CATEGORY_UPDATE_SUCCESS = "将笔记目录【{{#updateReqVO.id}}】重命名为【{{#updateReqVO.name}}】";
    String OA_NOTE_CATEGORY_DELETE_SUB_TYPE = "删除笔记目录";
    String OA_NOTE_CATEGORY_DELETE_SUCCESS = "删除了笔记目录【{{#id}}】及其下的笔记";

    // ======================= OA_SUPPLY_ITEM 用品台账 =======================

    String OA_SUPPLY_ITEM_TYPE = "OA 用品台账";
    String OA_SUPPLY_ITEM_CREATE_SUB_TYPE = "创建用品";
    String OA_SUPPLY_ITEM_CREATE_SUCCESS = "创建了用品【{{#createReqVO.name}}】（编码 {{#createReqVO.no}}），部门【{{#createReqVO.deptId}}】，初始库存 {{#createReqVO.stockQuantity}}";
    String OA_SUPPLY_ITEM_UPDATE_SUB_TYPE = "更新用品";
    String OA_SUPPLY_ITEM_UPDATE_SUCCESS = "更新了用品【{{#updateReqVO.id}}】的名称为【{{#updateReqVO.name}}】，库存 {{#updateReqVO.stockQuantity}}";
    String OA_SUPPLY_ITEM_DELETE_SUB_TYPE = "删除用品";
    String OA_SUPPLY_ITEM_DELETE_SUCCESS = "删除了用品【{{#id}}】";
    String OA_SUPPLY_ITEM_STOCK_IN_SUB_TYPE = "用品入库";
    String OA_SUPPLY_ITEM_STOCK_IN_SUCCESS = "为用品【{{#reqVO.id}}】入库 {{#reqVO.quantity}} 件";

    // ======================= OA_SUPPLY_ISSUE 用品发放与归还 =======================

    String OA_SUPPLY_ISSUE_TYPE = "OA 用品发放";
    String OA_SUPPLY_ISSUE_ISSUE_SUB_TYPE = "发放用品";
    String OA_SUPPLY_ISSUE_ISSUE_SUCCESS = "发放了领用明细【{{#reqVO.id}}】的 {{#reqVO.issuedQuantity}} 件用品，并从库存扣减";
    String OA_SUPPLY_ISSUE_RETURN_SUB_TYPE = "归还用品";
    String OA_SUPPLY_ISSUE_RETURN_SUCCESS = "归还了领用明细【{{#reqVO.id}}】的 {{#reqVO.quantity}} 件用品，并补回库存";

    // ======================= OA_MEETING_ROOM 会议室 =======================

    String OA_MEETING_ROOM_TYPE = "OA 会议室";
    String OA_MEETING_ROOM_CREATE_SUB_TYPE = "创建会议室";
    String OA_MEETING_ROOM_CREATE_SUCCESS = "创建了会议室【{{#room.name}}】（编号 {{#room.id}}），坐席 {{#room.seatCount}}";
    String OA_MEETING_ROOM_UPDATE_SUB_TYPE = "修改会议室";
    String OA_MEETING_ROOM_UPDATE_SUCCESS = "修改了会议室【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String OA_MEETING_ROOM_DELETE_SUB_TYPE = "删除会议室";
    String OA_MEETING_ROOM_DELETE_SUCCESS = "删除了会议室【{{#id}}】";

    // ======================= OA_MEETING_ROOM_BOOKING 会议室预定 =======================

    String OA_MEETING_ROOM_BOOKING_TYPE = "OA 会议室预定";
    String OA_MEETING_ROOM_BOOKING_CREATE_SUB_TYPE = "创建会议室预定";
    String OA_MEETING_ROOM_BOOKING_CREATE_SUCCESS = "创建了会议室预定【{{#booking.no}}】（编号 {{#booking.id}}），会议室 {{#booking.roomId}}，开始时间 {{#booking.startTime}}";
    String OA_MEETING_ROOM_BOOKING_UPDATE_SUB_TYPE = "修改会议室预定";
    String OA_MEETING_ROOM_BOOKING_UPDATE_SUCCESS = "修改了会议室预定【{{#updateReqVO.id}}】，会议室 {{#updateReqVO.roomId}}";
    String OA_MEETING_ROOM_BOOKING_DELETE_SUB_TYPE = "删除会议室预定";
    String OA_MEETING_ROOM_BOOKING_DELETE_SUCCESS = "删除了会议室预定【{{#id}}】";
    String OA_MEETING_ROOM_BOOKING_SUBMIT_SUB_TYPE = "提交会议室预定";
    String OA_MEETING_ROOM_BOOKING_SUBMIT_SUCCESS = "提交了会议室预定【{{#id}}】，审批={{#needApproval}}";
    String OA_MEETING_ROOM_BOOKING_CANCEL_SUB_TYPE = "取消会议室预定";
    String OA_MEETING_ROOM_BOOKING_CANCEL_SUCCESS = "对会议室预定【{{#id}}】执行了{{#cancelAction}}";
    String OA_MEETING_ROOM_BOOKING_START_SUB_TYPE = "开始使用会议室";
    String OA_MEETING_ROOM_BOOKING_START_SUCCESS = "开始了会议室预定【{{#id}}】的使用";
    String OA_MEETING_ROOM_BOOKING_FINISH_SUB_TYPE = "结束使用会议室";
    String OA_MEETING_ROOM_BOOKING_FINISH_SUCCESS = "结束了会议室预定【{{#id}}】的使用";

    // ======================= OA_FILE_NODE 云盘节点 =======================

    String OA_FILE_NODE_TYPE = "OA 云盘节点";
    String OA_FILE_NODE_CREATE_SUB_TYPE = "创建云盘节点";
    String OA_FILE_NODE_CREATE_SUCCESS = "在目录【{{#reqVO.parentId}}】下创建了节点【{{#reqVO.name}}】";
    String OA_FILE_NODE_RENAME_SUB_TYPE = "重命名云盘节点";
    String OA_FILE_NODE_RENAME_SUCCESS = "把节点【{{#reqVO.id}}】重命名为【{{#reqVO.name}}】";
    String OA_FILE_NODE_MOVE_SUB_TYPE = "移动云盘节点";
    String OA_FILE_NODE_MOVE_SUCCESS = "把节点【{{#reqVO.id}}】移动到目录【{{#reqVO.parentId}}】";
    String OA_FILE_NODE_COPY_SUB_TYPE = "复制云盘节点";
    String OA_FILE_NODE_COPY_SUCCESS = "把节点【{{#reqVO.id}}】复制到目录【{{#reqVO.parentId}}】";
    String OA_FILE_NODE_RECYCLE_SUB_TYPE = "移入回收站";
    String OA_FILE_NODE_RECYCLE_SUCCESS = "把节点【{{#id}}】移入回收站";
    String OA_FILE_NODE_RESTORE_SUB_TYPE = "从回收站恢复";
    String OA_FILE_NODE_RESTORE_SUCCESS = "从回收站恢复了节点【{{#id}}】";
    String OA_FILE_NODE_DELETE_SUB_TYPE = "彻底删除云盘节点";
    String OA_FILE_NODE_DELETE_SUCCESS = "彻底删除了节点【{{#id}}】";

    // ======================= OA_FILE_FAVORITE 云盘收藏 =======================

    String OA_FILE_FAVORITE_TYPE = "OA 云盘收藏";
    String OA_FILE_FAVORITE_CREATE_SUB_TYPE = "收藏云盘节点";
    String OA_FILE_FAVORITE_CREATE_SUCCESS = "收藏了云盘节点【{{#nodeId}}】";
    String OA_FILE_FAVORITE_DELETE_SUB_TYPE = "取消收藏云盘节点";
    String OA_FILE_FAVORITE_DELETE_SUCCESS = "取消收藏了云盘节点【{{#nodeId}}】";

    // ======================= OA_DISCUSSION 讨论 =======================

    String OA_DISCUSSION_TYPE = "OA 讨论";
    String OA_DISCUSSION_CREATE_SUB_TYPE = "发起讨论";
    String OA_DISCUSSION_CREATE_SUCCESS = "发起了讨论【{{#createReqVO.title}}】";
    String OA_DISCUSSION_UPDATE_SUB_TYPE = "修改讨论";
    String OA_DISCUSSION_UPDATE_SUCCESS = "修改了讨论【{{#updateReqVO.title}}】（编号 {{#updateReqVO.id}}）";
    String OA_DISCUSSION_DELETE_SUB_TYPE = "删除讨论";
    String OA_DISCUSSION_DELETE_SUCCESS = "删除了讨论【{{#id}}】";

    // ======================= OA_DISCUSSION_REPLY 讨论回复 =======================

    String OA_DISCUSSION_REPLY_TYPE = "OA 讨论回复";
    String OA_DISCUSSION_REPLY_CREATE_SUB_TYPE = "发表讨论回复";
    String OA_DISCUSSION_REPLY_CREATE_SUCCESS = "在讨论【{{#createReqVO.discussionId}}】下发表了回复";
    String OA_DISCUSSION_REPLY_DELETE_SUB_TYPE = "删除讨论回复";
    String OA_DISCUSSION_REPLY_DELETE_SUCCESS = "删除了讨论回复【{{#id}}】";

    // ======================= OA_DISCUSSION_LIKE 讨论点赞 =======================

    String OA_DISCUSSION_LIKE_TYPE = "OA 讨论点赞";
    String OA_DISCUSSION_LIKE_CREATE_SUB_TYPE = "点赞讨论";
    String OA_DISCUSSION_LIKE_CREATE_SUCCESS = "点赞了讨论【{{#discussionId}}】（回复 {{#replyId}}）";
    String OA_DISCUSSION_LIKE_DELETE_SUB_TYPE = "取消点赞";
    String OA_DISCUSSION_LIKE_DELETE_SUCCESS = "取消了讨论【{{#discussionId}}】的点赞";

    // ======================= OA_DISCUSSION_VOTE 讨论投票 =======================

    String OA_DISCUSSION_VOTE_TYPE = "OA 讨论投票";
    String OA_DISCUSSION_VOTE_VOTE_SUB_TYPE = "参与讨论投票";
    String OA_DISCUSSION_VOTE_VOTE_SUCCESS = "参与了讨论【{{#discussionId}}】的投票";

    // ======================= OA_NOTE 笔记（补充动作） =======================

    String OA_NOTE_DELETE_RECEIVED_SUB_TYPE = "移除收到的笔记";
    String OA_NOTE_DELETE_RECEIVED_SUCCESS = "移除了收到的笔记【{{#id}}】";
    String OA_NOTE_FAVORITE_SUB_TYPE = "切换笔记收藏";
    String OA_NOTE_FAVORITE_SUCCESS = "把笔记【{{#id}}】的收藏状态改为 {{#favorite}}";

    // ======================= OA_MAIL_ACCOUNT 企业邮箱账号（补充动作） =======================

    String OA_MAIL_ACCOUNT_TEST_SUB_TYPE = "测试邮箱连接";
    String OA_MAIL_ACCOUNT_TEST_SUCCESS = "测试了邮箱账号【{{#id}}】的连接";
    String OA_MAIL_ACCOUNT_SET_DEFAULT_SUB_TYPE = "设置默认邮箱账号";
    String OA_MAIL_ACCOUNT_SET_DEFAULT_SUCCESS = "把邮箱账号【{{#id}}】设为默认账号";

    // ======================= OA_MAIL_PROVIDER 邮箱服务配置 =======================

    String OA_MAIL_PROVIDER_TYPE = "OA 邮箱服务配置";
    String OA_MAIL_PROVIDER_CREATE_SUB_TYPE = "创建邮箱服务配置";
    String OA_MAIL_PROVIDER_CREATE_SUCCESS = "创建了邮箱服务配置【{{#reqVO.name}}】（编号 {{#newId}}）";
    String OA_MAIL_PROVIDER_UPDATE_SUB_TYPE = "更新邮箱服务配置";
    String OA_MAIL_PROVIDER_UPDATE_SUCCESS = "更新了邮箱服务配置【{{#reqVO.name}}】（编号 {{#reqVO.id}}）";
    String OA_MAIL_PROVIDER_DELETE_SUB_TYPE = "删除邮箱服务配置";
    String OA_MAIL_PROVIDER_DELETE_SUCCESS = "删除了邮箱服务配置【{{#id}}】";

    // ======================= OA_MAIL_MESSAGE 邮件 =======================

    String OA_MAIL_MESSAGE_TYPE = "OA 邮件";
    String OA_MAIL_MESSAGE_SYNC_SUB_TYPE = "同步邮件列表";
    String OA_MAIL_MESSAGE_SYNC_SUCCESS = "同步了邮箱账号【{{#accountId}}】的邮件，新增 {{#_ret}} 封";
    String OA_MAIL_MESSAGE_READ_SUB_TYPE = "更新邮件已读状态";
    String OA_MAIL_MESSAGE_READ_SUCCESS = "把邮件【{{#id}}】的已读状态改为 {{#readStatus}}";
    String OA_MAIL_MESSAGE_DELETE_SUB_TYPE = "删除邮件";
    String OA_MAIL_MESSAGE_DELETE_SUCCESS = "删除了邮件【{{#id}}】";
    String OA_MAIL_MESSAGE_RESTORE_SUB_TYPE = "恢复邮件";
    String OA_MAIL_MESSAGE_RESTORE_SUCCESS = "恢复了邮件【{{#id}}】";
    String OA_MAIL_MESSAGE_SAVE_DRAFT_SUB_TYPE = "保存邮件草稿";
    String OA_MAIL_MESSAGE_SAVE_DRAFT_SUCCESS = "保存了邮件草稿【{{#newId}}】";

    // ======================= OA_ANNOUNCEMENT 公告（补充动作） =======================

    String OA_ANNOUNCEMENT_DELETE_RECEIVED_SUB_TYPE = "移除收到的公告";
    String OA_ANNOUNCEMENT_DELETE_RECEIVED_SUCCESS = "移除了收到的公告【{{#id}}】";
    String OA_ANNOUNCEMENT_FORWARD_SUB_TYPE = "转发公告";
    String OA_ANNOUNCEMENT_FORWARD_SUCCESS = "转发了公告【{{#id}}】";
    String OA_ANNOUNCEMENT_READ_SUB_TYPE = "更新公告已读状态";
    String OA_ANNOUNCEMENT_READ_SUCCESS = "把公告【{{#id}}】的已读状态更新为已读";

    // ======================= OA_SCHEDULE 日程 =======================

    String OA_SCHEDULE_TYPE = "OA 日程";
    String OA_SCHEDULE_CREATE_SUB_TYPE = "创建日程";
    String OA_SCHEDULE_CREATE_SUCCESS = "创建了日程【{{#createReqVO.title}}】，开始时间 {{#createReqVO.startTime}}";
    String OA_SCHEDULE_UPDATE_SUB_TYPE = "修改日程";
    String OA_SCHEDULE_UPDATE_SUCCESS = "修改了日程【{{#updateReqVO.title}}】（编号 {{#updateReqVO.id}}）";
    String OA_SCHEDULE_DELETE_SUB_TYPE = "删除日程";
    String OA_SCHEDULE_DELETE_SUCCESS = "删除了日程【{{#id}}】";
    String OA_SCHEDULE_READ_SUB_TYPE = "更新日程已读状态";
    String OA_SCHEDULE_READ_SUCCESS = "把日程【{{#id}}】的提醒更新为已读";

    // ======================= OA_PLAN 工作计划 =======================

    String OA_PLAN_TYPE = "OA 工作计划";
    String OA_PLAN_CREATE_SUB_TYPE = "创建工作计划";
    String OA_PLAN_CREATE_SUCCESS = "创建了工作计划【{{#createReqVO.title}}】";
    String OA_PLAN_UPDATE_SUB_TYPE = "修改工作计划";
    String OA_PLAN_UPDATE_SUCCESS = "修改了工作计划【{{#updateReqVO.title}}】（编号 {{#updateReqVO.id}}）";
    String OA_PLAN_DELETE_SUB_TYPE = "删除工作计划";
    String OA_PLAN_DELETE_SUCCESS = "删除了工作计划【{{#id}}】";
    String OA_PLAN_COMMENT_SUB_TYPE = "添加计划评论";
    String OA_PLAN_COMMENT_SUCCESS = "给工作计划【{{#id}}】添加了评论，长度 {{#comment.length()}}";

    // ======================= OA_OFFICIAL_DOC_RECEIVE 收文 =======================

    String OA_OFFICIAL_DOC_RECEIVE_TYPE = "OA 收文";
    String OA_OFFICIAL_DOC_RECEIVE_CREATE_SUB_TYPE = "登记收文";
    String OA_OFFICIAL_DOC_RECEIVE_CREATE_SUCCESS = "登记了收文【{{#reqVO.title}}】，文号 {{#reqVO.documentNo}}";
    String OA_OFFICIAL_DOC_RECEIVE_UPDATE_SUB_TYPE = "修改收文";
    String OA_OFFICIAL_DOC_RECEIVE_UPDATE_SUCCESS = "修改了收文【{{#reqVO.title}}】（编号 {{#reqVO.id}}）";
    String OA_OFFICIAL_DOC_RECEIVE_DELETE_SUB_TYPE = "删除收文";
    String OA_OFFICIAL_DOC_RECEIVE_DELETE_SUCCESS = "删除了收文【{{#id}}】";
    String OA_OFFICIAL_DOC_RECEIVE_CLAIM_SUB_TYPE = "签收收文";
    String OA_OFFICIAL_DOC_RECEIVE_CLAIM_SUCCESS = "签收了收文【{{#id}}】";
    String OA_OFFICIAL_DOC_RECEIVE_SUBMIT_SUB_TYPE = "提交收文办理";
    String OA_OFFICIAL_DOC_RECEIVE_SUBMIT_SUCCESS = "提交了收文【{{#id}}】的办理";
    String OA_OFFICIAL_DOC_RECEIVE_CANCEL_SUB_TYPE = "撤销收文办理";
    String OA_OFFICIAL_DOC_RECEIVE_CANCEL_SUCCESS = "撤销了收文【{{#id}}】的办理";

    // ======================= OA_OFFICIAL_DOC_SEND 发文 =======================

    String OA_OFFICIAL_DOC_SEND_TYPE = "OA 发文";
    String OA_OFFICIAL_DOC_SEND_CREATE_SUB_TYPE = "创建发文";
    String OA_OFFICIAL_DOC_SEND_CREATE_SUCCESS = "创建了发文【{{#reqVO.title}}】";
    String OA_OFFICIAL_DOC_SEND_UPDATE_SUB_TYPE = "修改发文";
    String OA_OFFICIAL_DOC_SEND_UPDATE_SUCCESS = "修改了发文【{{#reqVO.title}}】（编号 {{#reqVO.id}}）";
    String OA_OFFICIAL_DOC_SEND_DELETE_SUB_TYPE = "删除发文";
    String OA_OFFICIAL_DOC_SEND_DELETE_SUCCESS = "删除了发文【{{#id}}】";
    String OA_OFFICIAL_DOC_SEND_SUBMIT_SUB_TYPE = "提交发文";
    String OA_OFFICIAL_DOC_SEND_SUBMIT_SUCCESS = "提交了发文【{{#id}}】的审批";
    String OA_OFFICIAL_DOC_SEND_CANCEL_SUB_TYPE = "撤销发文审批";
    String OA_OFFICIAL_DOC_SEND_CANCEL_SUCCESS = "撤销了发文【{{#id}}】的审批";

    // ======================= OA_OFFICIAL_DOC_TEMPLATE 公文模板 =======================

    String OA_OFFICIAL_DOC_TEMPLATE_TYPE = "OA 公文模板";
    String OA_OFFICIAL_DOC_TEMPLATE_CREATE_SUB_TYPE = "创建公文模板";
    String OA_OFFICIAL_DOC_TEMPLATE_CREATE_SUCCESS = "创建了公文模板【{{#reqVO.name}}】";
    String OA_OFFICIAL_DOC_TEMPLATE_UPDATE_SUB_TYPE = "修改公文模板";
    String OA_OFFICIAL_DOC_TEMPLATE_UPDATE_SUCCESS = "修改了公文模板【{{#reqVO.name}}】（编号 {{#reqVO.id}}）";
    String OA_OFFICIAL_DOC_TEMPLATE_DELETE_SUB_TYPE = "删除公文模板";
    String OA_OFFICIAL_DOC_TEMPLATE_DELETE_SUCCESS = "删除了公文模板【{{#id}}】";

    // ======================= OA_TASK 任务 =======================

    String OA_TASK_TYPE = "OA 任务";
    String OA_TASK_CREATE_SUB_TYPE = "创建任务";
    String OA_TASK_CREATE_SUCCESS = "创建了任务【{{#createReqVO.title}}】";
    String OA_TASK_UPDATE_SUB_TYPE = "修改任务";
    String OA_TASK_UPDATE_SUCCESS = "修改了任务【{{#updateReqVO.title}}】（编号 {{#updateReqVO.id}}）";
    String OA_TASK_DELETE_SUB_TYPE = "删除任务";
    String OA_TASK_DELETE_SUCCESS = "删除了任务【{{#id}}】";
    String OA_TASK_DELETE_RECEIVED_SUB_TYPE = "移除收到的任务";
    String OA_TASK_DELETE_RECEIVED_SUCCESS = "移除了收到的任务【{{#id}}】";
    String OA_TASK_FEEDBACK_SUB_TYPE = "反馈任务进度";
    String OA_TASK_FEEDBACK_SUCCESS = "反馈了任务【{{#createReqVO.taskId}}】，状态 {{#createReqVO.status}}";

    // ======================= OA_WORK_REPORT 工作周报 =======================

    String OA_WORK_REPORT_TYPE = "OA 工作周报";
    String OA_WORK_REPORT_CREATE_SUB_TYPE = "创建工作周报";
    String OA_WORK_REPORT_CREATE_SUCCESS = "创建了工作周报【{{#createReqVO.title}}】";
    String OA_WORK_REPORT_UPDATE_SUB_TYPE = "修改工作周报";
    String OA_WORK_REPORT_UPDATE_SUCCESS = "修改了工作周报【{{#updateReqVO.title}}】（编号 {{#updateReqVO.id}}）";
    String OA_WORK_REPORT_DELETE_SUB_TYPE = "删除工作周报";
    String OA_WORK_REPORT_DELETE_SUCCESS = "删除了工作周报【{{#id}}】";
    String OA_WORK_REPORT_SUBMIT_SUB_TYPE = "提交工作周报";
    String OA_WORK_REPORT_SUBMIT_SUCCESS = "提交了工作周报【{{#id}}】";
    String OA_WORK_REPORT_CANCEL_SUB_TYPE = "撤销工作周报";
    String OA_WORK_REPORT_CANCEL_SUCCESS = "撤销了工作周报【{{#id}}】的提交";

    // ======================= OA_VEHICLE 车辆 =======================

    String OA_VEHICLE_TYPE = "OA 车辆";
    String OA_VEHICLE_CREATE_SUB_TYPE = "登记车辆";
    String OA_VEHICLE_CREATE_SUCCESS = "登记了车辆【{{#createReqVO.no}}】（{{#createReqVO.name}}）";
    String OA_VEHICLE_UPDATE_SUB_TYPE = "修改车辆";
    String OA_VEHICLE_UPDATE_SUCCESS = "修改了车辆【{{#updateReqVO.no}}】（编号 {{#updateReqVO.id}}）";
    String OA_VEHICLE_DELETE_SUB_TYPE = "删除车辆";
    String OA_VEHICLE_DELETE_SUCCESS = "删除了车辆【{{#id}}】";

    // ======================= OA_ATTENDANCE 考勤（补充动作） =======================

    String OA_ATTENDANCE_CLOCK_SUB_TYPE = "考勤打卡";
    String OA_ATTENDANCE_CLOCK_SUCCESS = "完成了一次考勤打卡";

}
