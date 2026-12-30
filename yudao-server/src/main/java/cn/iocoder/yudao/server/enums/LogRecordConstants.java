package cn.iocoder.yudao.server.enums;

/**
 * Operate-log constants for the server module (demo commerce and the security showcase).
 * 宿主模块的操作日志常量（演示商品与安全演示）。
 */
public interface LogRecordConstants {

    // ======================= SERVER_PRODUCTS 演示商品 =======================

    String SERVER_PRODUCTS_TYPE = "SERVER 演示商品";
    String SERVER_PRODUCTS_CREATE_SUB_TYPE = "创建演示商品";
    String SERVER_PRODUCTS_CREATE_SUCCESS = "创建了演示商品【{{#createReqVO.name}}】（编号 {{#newId}}）";
    String SERVER_PRODUCTS_UPDATE_SUB_TYPE = "更新演示商品";
    String SERVER_PRODUCTS_UPDATE_SUCCESS = "更新了演示商品【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String SERVER_PRODUCTS_DELETE_SUB_TYPE = "删除演示商品";
    String SERVER_PRODUCTS_DELETE_SUCCESS = "删除了演示商品【{{#id}}】";
    String SERVER_PRODUCTS_DELETE_LIST_SUB_TYPE = "批量删除演示商品";
    String SERVER_PRODUCTS_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个演示商品";

    // ======================= SERVER_SECURITY_SHOWCASE 安全演示 =======================

    String SERVER_SECURITY_SHOWCASE_TYPE = "SERVER 安全演示";
    String SERVER_SECURITY_SHOWCASE_RUN_SUB_TYPE = "运行安全演示场景";
    String SERVER_SECURITY_SHOWCASE_RUN_SUCCESS = "运行了安全演示场景【{{#id}}】";

    // ======================= SERVER_AI_GOVERNANCE AI 治理 =======================

    String SERVER_AI_GOVERNANCE_TYPE = "SERVER AI 治理";
    String SERVER_AI_GOVERNANCE_CONFIRM_APPROVE_SUB_TYPE = "确认批准";
    String SERVER_AI_GOVERNANCE_CONFIRM_DECLINE_SUB_TYPE = "确认拒绝";
    String SERVER_AI_GOVERNANCE_CONFIRM_RETRY_SUB_TYPE = "确认重试";
    String SERVER_AI_GOVERNANCE_ASSISTANT_CHAT_SUB_TYPE = "助手对话";

}
