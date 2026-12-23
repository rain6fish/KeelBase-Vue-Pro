package cn.iocoder.yudao.module.ai.enums;

/**
 * AI 模块的操作日志常量
 *
 * Operation-log constants for the ai module.
 */
public interface LogRecordConstants {

    // ======================= AI_API_KEY API 密钥 =======================

    String AI_API_KEY_TYPE = "AI 密钥";
    String AI_API_KEY_CREATE_SUB_TYPE = "创建 API 密钥";
    String AI_API_KEY_CREATE_SUCCESS = "创建了 API 密钥【{{#createReqVO.name}}】（平台 {{#createReqVO.platform}}，编号 {{#newId}}）";
    String AI_API_KEY_UPDATE_SUB_TYPE = "更新 API 密钥";
    String AI_API_KEY_UPDATE_SUCCESS = "更新了 API 密钥【{{#updateReqVO.name}}】（平台 {{#updateReqVO.platform}}，编号 {{#updateReqVO.id}}）";
    String AI_API_KEY_DELETE_SUB_TYPE = "删除 API 密钥";
    String AI_API_KEY_DELETE_SUCCESS = "删除了 API 密钥【{{#apiKeyName}}】（编号 {{#id}}）";

    // ======================= AI_TOOL 工具 =======================

    String AI_TOOL_TYPE = "AI 工具";
    String AI_TOOL_CREATE_SUB_TYPE = "创建 AI 工具";
    String AI_TOOL_CREATE_SUCCESS = "创建了 AI 工具【{{#createReqVO.name}}】（编号 {{#newId}}）";
    String AI_TOOL_UPDATE_SUB_TYPE = "更新 AI 工具";
    String AI_TOOL_UPDATE_SUCCESS = "更新了 AI 工具【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String AI_TOOL_DELETE_SUB_TYPE = "删除 AI 工具";
    String AI_TOOL_DELETE_SUCCESS = "删除了 AI 工具（编号 {{#id}}）";

    // ======================= AI_MODEL 模型 =======================

    String AI_MODEL_TYPE = "AI 模型";
    String AI_MODEL_CREATE_SUB_TYPE = "创建 AI 模型";
    String AI_MODEL_CREATE_SUCCESS = "创建了 AI 模型【{{#createReqVO.name}}】（标识 {{#createReqVO.model}}，编号 {{#newId}}）";
    String AI_MODEL_UPDATE_SUB_TYPE = "更新 AI 模型";
    String AI_MODEL_UPDATE_SUCCESS = "更新了 AI 模型【{{#updateReqVO.name}}】（标识 {{#updateReqVO.model}}，编号 {{#updateReqVO.id}}）";
    String AI_MODEL_DELETE_SUB_TYPE = "删除 AI 模型";
    String AI_MODEL_DELETE_SUCCESS = "删除了 AI 模型【{{#modelName}}】（编号 {{#id}}）";

    // ======================= AI_WORKFLOW 工作流 =======================

    String AI_WORKFLOW_TYPE = "AI 工作流";
    String AI_WORKFLOW_CREATE_SUB_TYPE = "创建 AI 工作流";
    String AI_WORKFLOW_CREATE_SUCCESS = "创建了 AI 工作流【{{#createReqVO.name}}】（编码 {{#createReqVO.code}}，编号 {{#newId}}）";
    String AI_WORKFLOW_UPDATE_SUB_TYPE = "更新 AI 工作流";
    String AI_WORKFLOW_UPDATE_SUCCESS = "更新了 AI 工作流【{{#updateReqVO.name}}】（编码 {{#updateReqVO.code}}，编号 {{#updateReqVO.id}}）";
    String AI_WORKFLOW_DELETE_SUB_TYPE = "删除 AI 工作流";
    String AI_WORKFLOW_DELETE_SUCCESS = "删除了 AI 工作流【{{#workflowName}}】（编号 {{#id}}）";

}
