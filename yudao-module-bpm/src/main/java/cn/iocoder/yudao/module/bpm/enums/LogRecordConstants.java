package cn.iocoder.yudao.module.bpm.enums;

/**
 * Operation-log constants for the bpm module.
 *
 * BPM 模块的操作日志常量。
 */
public interface LogRecordConstants {

    // ======================= BPM_TASK 任务 =======================

    String BPM_TASK_TYPE = "BPM 任务";
    String BPM_TASK_APPROVE_SUB_TYPE = "通过任务";
    String BPM_TASK_APPROVE_SUCCESS = "通过了任务【{{#reqVO.id}}】，审批意见长度 {{#reqVO.reason == null ? 0 : #reqVO.reason.length()}} 字";
    String BPM_TASK_REJECT_SUB_TYPE = "不通过任务";
    String BPM_TASK_REJECT_SUCCESS = "驳回了任务【{{#reqVO.id}}】，审批意见长度 {{#reqVO.reason == null ? 0 : #reqVO.reason.length()}} 字";
    String BPM_TASK_RETURN_SUB_TYPE = "退回任务";
    String BPM_TASK_RETURN_SUCCESS = "把任务【{{#reqVO.id}}】退回到节点【{{#reqVO.targetTaskDefinitionKey}}】，审批意见长度 {{#reqVO.reason == null ? 0 : #reqVO.reason.length()}} 字";
    String BPM_TASK_DELEGATE_SUB_TYPE = "委派任务";
    String BPM_TASK_DELEGATE_SUCCESS = "把任务【{{#reqVO.id}}】委派给用户【{{#reqVO.delegateUserId}}】，审批意见长度 {{#reqVO.reason == null ? 0 : #reqVO.reason.length()}} 字";
    String BPM_TASK_TRANSFER_SUB_TYPE = "转派任务";
    String BPM_TASK_TRANSFER_SUCCESS = "把任务【{{#reqVO.id}}】转派给用户【{{#reqVO.assigneeUserId}}】，审批意见长度 {{#reqVO.reason == null ? 0 : #reqVO.reason.length()}} 字";
    String BPM_TASK_CREATE_SIGN_SUB_TYPE = "加签任务";
    String BPM_TASK_CREATE_SIGN_SUCCESS = "给任务【{{#reqVO.id}}】加签 {{#reqVO.userIds.size()}} 人（类型 {{#reqVO.type}}），审批意见长度 {{#reqVO.reason == null ? 0 : #reqVO.reason.length()}} 字";
    String BPM_TASK_DELETE_SIGN_SUB_TYPE = "减签任务";
    String BPM_TASK_DELETE_SIGN_SUCCESS = "对任务【{{#reqVO.id}}】减签，审批意见长度 {{#reqVO.reason == null ? 0 : #reqVO.reason.length()}} 字";
    String BPM_TASK_COPY_SUB_TYPE = "抄送任务";
    String BPM_TASK_COPY_SUCCESS = "把任务【{{#reqVO.id}}】抄送给 {{#reqVO.copyUserIds.size()}} 人，审批意见长度 {{#reqVO.reason == null ? 0 : #reqVO.reason.length()}} 字";
    String BPM_TASK_WITHDRAW_SUB_TYPE = "撤回任务";
    String BPM_TASK_WITHDRAW_SUCCESS = "撤回了任务【{{#taskId}}】";

    // ======================= BPM_PROCESS_INSTANCE 流程实例 =======================

    String BPM_PROCESS_INSTANCE_TYPE = "BPM 流程实例";
    String BPM_PROCESS_INSTANCE_CREATE_SUB_TYPE = "发起流程实例";
    String BPM_PROCESS_INSTANCE_CREATE_SUCCESS = "发起了流程实例【{{#_ret}}】，流程定义【{{#createReqVO.processDefinitionId}}】";
    String BPM_PROCESS_INSTANCE_CANCEL_BY_START_USER_SUB_TYPE = "发起人取消流程实例";
    String BPM_PROCESS_INSTANCE_CANCEL_BY_START_USER_SUCCESS = "发起人取消了流程实例【{{#cancelReqVO.id}}】，原因长度 {{#cancelReqVO.reason == null ? 0 : #cancelReqVO.reason.length()}} 字";
    String BPM_PROCESS_INSTANCE_CANCEL_BY_ADMIN_SUB_TYPE = "管理员取消流程实例";
    String BPM_PROCESS_INSTANCE_CANCEL_BY_ADMIN_SUCCESS = "管理员取消了流程实例【{{#cancelReqVO.id}}】，原因长度 {{#cancelReqVO.reason == null ? 0 : #cancelReqVO.reason.length()}} 字";

    // ======================= BPM_MODEL 流程模型 =======================

    String BPM_MODEL_TYPE = "BPM 流程模型";
    String BPM_MODEL_CREATE_SUB_TYPE = "创建流程模型";
    String BPM_MODEL_CREATE_SUCCESS = "创建了流程模型【{{#createReqVO.name}}】，标识【{{#createReqVO.key}}】";
    String BPM_MODEL_IMPORT_SUB_TYPE = "导入流程模型";
    String BPM_MODEL_IMPORT_SUCCESS = "导入了流程模型【{{#reqVO.name}}】，标识【{{#reqVO.key}}】";
    String BPM_MODEL_DEPLOY_SUB_TYPE = "部署流程模型";
    String BPM_MODEL_DEPLOY_SUCCESS = "部署了流程模型【{{#id}}】";
    String BPM_MODEL_UPDATE_STATE_SUB_TYPE = "更新流程模型状态";
    String BPM_MODEL_UPDATE_STATE_SUCCESS = "把流程模型【{{#id}}】的状态改为 {{#state}}";
    String BPM_MODEL_UPDATE_BPMN_SUB_TYPE = "更新流程模型 BPMN";
    String BPM_MODEL_UPDATE_BPMN_SUCCESS = "更新了流程模型【{{#id}}】的 BPMN 内容，长度 {{#bpmnXml == null ? 0 : #bpmnXml.length()}} 字";
    String BPM_MODEL_DELETE_SUB_TYPE = "删除流程模型";
    String BPM_MODEL_DELETE_SUCCESS = "删除了流程模型【{{#id}}】";
    String BPM_MODEL_CLEAN_SUB_TYPE = "清理流程模型";
    String BPM_MODEL_CLEAN_SUCCESS = "清理了流程模型【{{#id}}】（标识 {{#modelKey}}），取消并删除了 {{#runningInstanceCount}} 个在跑实例、{{#historicInstanceCount}} 条历史实例、{{#taskCount}} 条任务";
    String BPM_MODEL_UPDATE_SUB_TYPE = "更新流程模型";
    String BPM_MODEL_UPDATE_SUCCESS = "更新了流程模型【{{#updateReqVO.name}}】，标识【{{#updateReqVO.key}}】";
    String BPM_MODEL_UPDATE_SORT_SUB_TYPE = "批量更新流程模型排序";
    String BPM_MODEL_UPDATE_SORT_SUCCESS = "调整了 {{#ids.size()}} 个流程模型的排序";
    String BPM_MODEL_SIMPLE_UPDATE_SUB_TYPE = "更新流程模型（简易设计器）";
    String BPM_MODEL_SIMPLE_UPDATE_SUCCESS = "用简易设计器更新了流程模型【{{#reqVO.id}}】";

    // ======================= BPM_PROCESS_LISTENER 流程监听器 =======================

    String BPM_PROCESS_LISTENER_TYPE = "BPM 流程监听器";
    String BPM_PROCESS_LISTENER_CREATE_SUB_TYPE = "创建流程监听器";
    String BPM_PROCESS_LISTENER_CREATE_SUCCESS = "创建了流程监听器【{{#createReqVO.name}}】，类型 {{#createReqVO.type}}，事件 {{#createReqVO.event}}";
    String BPM_PROCESS_LISTENER_UPDATE_SUB_TYPE = "更新流程监听器";
    String BPM_PROCESS_LISTENER_UPDATE_SUCCESS = "更新了流程监听器【{{#updateReqVO.id}}】，名字【{{#updateReqVO.name}}】";
    String BPM_PROCESS_LISTENER_DELETE_SUB_TYPE = "删除流程监听器";
    String BPM_PROCESS_LISTENER_DELETE_SUCCESS = "删除了流程监听器【{{#id}}】";

    // ======================= BPM_PROCESS_EXPRESSION 流程表达式 =======================

    String BPM_PROCESS_EXPRESSION_TYPE = "BPM 流程表达式";
    String BPM_PROCESS_EXPRESSION_CREATE_SUB_TYPE = "创建流程表达式";
    String BPM_PROCESS_EXPRESSION_CREATE_SUCCESS = "创建了流程表达式【{{#createReqVO.name}}】";
    String BPM_PROCESS_EXPRESSION_UPDATE_SUB_TYPE = "更新流程表达式";
    String BPM_PROCESS_EXPRESSION_UPDATE_SUCCESS = "更新了流程表达式【{{#updateReqVO.id}}】，名字【{{#updateReqVO.name}}】";
    String BPM_PROCESS_EXPRESSION_DELETE_SUB_TYPE = "删除流程表达式";
    String BPM_PROCESS_EXPRESSION_DELETE_SUCCESS = "删除了流程表达式【{{#id}}】";

    // ======================= BPM_CATEGORY 流程分类 =======================

    String BPM_CATEGORY_TYPE = "BPM 流程分类";
    String BPM_CATEGORY_CREATE_SUB_TYPE = "创建流程分类";
    String BPM_CATEGORY_CREATE_SUCCESS = "创建了流程分类【{{#createReqVO.name}}】（编码 {{#createReqVO.code}}，编号 {{#newId}}）";
    String BPM_CATEGORY_UPDATE_SUB_TYPE = "更新流程分类";
    String BPM_CATEGORY_UPDATE_SUCCESS = "更新了流程分类【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String BPM_CATEGORY_UPDATE_SORT_SUB_TYPE = "批量更新流程分类排序";
    String BPM_CATEGORY_UPDATE_SORT_SUCCESS = "调整了 {{#ids.size()}} 个流程分类的排序";
    String BPM_CATEGORY_DELETE_SUB_TYPE = "删除流程分类";
    String BPM_CATEGORY_DELETE_SUCCESS = "删除了流程分类【{{#categoryName}}】（编号 {{#id}}）";

    // ======================= BPM_FORM 流程表单 =======================

    String BPM_FORM_TYPE = "BPM 流程表单";
    String BPM_FORM_CREATE_SUB_TYPE = "创建流程表单";
    String BPM_FORM_CREATE_SUCCESS = "创建了流程表单【{{#createReqVO.name}}】（编号 {{#newId}}）";
    String BPM_FORM_UPDATE_SUB_TYPE = "更新流程表单";
    String BPM_FORM_UPDATE_SUCCESS = "更新了流程表单【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String BPM_FORM_DELETE_SUB_TYPE = "删除流程表单";
    String BPM_FORM_DELETE_SUCCESS = "删除了流程表单【{{#formName}}】（编号 {{#id}}）";

    // ======================= BPM_USER_GROUP 用户组 =======================

    String BPM_USER_GROUP_TYPE = "BPM 用户组";
    String BPM_USER_GROUP_CREATE_SUB_TYPE = "创建用户组";
    String BPM_USER_GROUP_CREATE_SUCCESS = "创建了用户组【{{#createReqVO.name}}】，成员 {{#createReqVO.userIds.size()}} 人（编号 {{#newId}}）";
    String BPM_USER_GROUP_UPDATE_SUB_TYPE = "更新用户组";
    String BPM_USER_GROUP_UPDATE_SUCCESS = "更新了用户组【{{#updateReqVO.name}}】，成员 {{#updateReqVO.userIds.size()}} 人（编号 {{#updateReqVO.id}}）";
    String BPM_USER_GROUP_DELETE_SUB_TYPE = "删除用户组";
    String BPM_USER_GROUP_DELETE_SUCCESS = "删除了用户组【{{#groupName}}】（编号 {{#id}}）";

    // ======================= BPM_COMMENT 流程评论 =======================

    String BPM_COMMENT_TYPE = "BPM 流程评论";
    String BPM_COMMENT_CREATE_SUB_TYPE = "添加流程评论";
    String BPM_COMMENT_CREATE_SUCCESS = "在流程任务【{{#reqVO.taskId}}】上添加了评论，内容长度 {{#messageLength}} 字";

    // ======================= BPM_OA_LEAVE OA 请假 =======================

    String BPM_OA_LEAVE_TYPE = "BPM OA 请假";
    String BPM_OA_LEAVE_CREATE_SUB_TYPE = "发起请假申请";
    String BPM_OA_LEAVE_CREATE_SUCCESS = "发起了请假申请（类型 {{#createReqVO.type}}，编号 {{#newId}}）";

}
