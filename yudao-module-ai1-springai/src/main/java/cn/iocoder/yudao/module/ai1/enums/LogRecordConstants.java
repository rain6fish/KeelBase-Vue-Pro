package cn.iocoder.yudao.module.ai1.enums;

/**
 * AI1 模块的操作日志常量
 *
 * Operation-log constants for the ai1 module.
 */
public interface LogRecordConstants {

    // ======================= AI1_PROVIDER 供应商 =======================

    String AI1_PROVIDER_TYPE = "AI1 供应商";
    String AI1_PROVIDER_CREATE_SUB_TYPE = "创建 AI1 供应商";
    String AI1_PROVIDER_CREATE_SUCCESS = "创建了 AI1 供应商【{{#createReqVO.name}}】（编号 {{#newId}}）";
    String AI1_PROVIDER_UPDATE_SUB_TYPE = "更新 AI1 供应商";
    String AI1_PROVIDER_UPDATE_SUCCESS = "更新了 AI1 供应商【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}，API 密钥{{#apiKeyAction}}）";
    String AI1_PROVIDER_DELETE_SUB_TYPE = "删除 AI1 供应商";
    String AI1_PROVIDER_DELETE_SUCCESS = "删除了 AI1 供应商【{{#providerName}}】（编号 {{#id}}）";
    String AI1_PROVIDER_DELETE_LIST_SUB_TYPE = "批量删除 AI1 供应商";
    String AI1_PROVIDER_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个 AI1 供应商，首个编号为 {{#ids[0]}}";

    // ======================= AI1_MCP MCP 连接 =======================

    String AI1_MCP_TYPE = "AI1 MCP";
    String AI1_MCP_CREATE_SUB_TYPE = "创建 MCP 连接";
    String AI1_MCP_CREATE_SUCCESS = "创建了 MCP 连接【{{#createReqVO.name}}】（传输方式 {{#createReqVO.transport}}，编号 {{#newId}}）";
    String AI1_MCP_UPDATE_SUB_TYPE = "更新 MCP 连接";
    String AI1_MCP_UPDATE_SUCCESS = "更新了 MCP 连接【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String AI1_MCP_DELETE_SUB_TYPE = "删除 MCP 连接";
    String AI1_MCP_DELETE_SUCCESS = "删除了 MCP 连接【{{#mcpName}}】（编号 {{#id}}）";
    String AI1_MCP_DELETE_LIST_SUB_TYPE = "批量删除 MCP 连接";
    String AI1_MCP_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个 MCP 连接，首个编号为 {{#ids[0]}}";

    // ======================= AI1_SKILL 技能 =======================

    String AI1_SKILL_TYPE = "AI1 技能";
    String AI1_SKILL_CREATE_SUB_TYPE = "创建 AI 技能";
    String AI1_SKILL_CREATE_SUCCESS = "创建了 AI 技能【{{#createReqVO.name}}】（编号 {{#newId}}）";
    String AI1_SKILL_UPDATE_SUB_TYPE = "更新 AI 技能";
    String AI1_SKILL_UPDATE_SUCCESS = "更新了 AI 技能【{{#updateReqVO.name}}】（编号 {{#updateReqVO.id}}）";
    String AI1_SKILL_DELETE_SUB_TYPE = "删除 AI 技能";
    String AI1_SKILL_DELETE_SUCCESS = "删除了 AI 技能【{{#skillName}}】（编号 {{#id}}）";
    String AI1_SKILL_DELETE_LIST_SUB_TYPE = "批量删除 AI 技能";
    String AI1_SKILL_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个 AI 技能，首个编号为 {{#ids[0]}}";

    // ======================= AI1_MODEL 模型 =======================

    String AI1_MODEL_TYPE = "AI1 模型";
    String AI1_MODEL_CREATE_SUB_TYPE = "创建 AI1 模型";
    String AI1_MODEL_CREATE_SUCCESS = "创建了 AI1 模型【{{#createReqVO.name}}】（标识 {{#createReqVO.model}}，编号 {{#newId}}）";
    String AI1_MODEL_UPDATE_SUB_TYPE = "更新 AI1 模型";
    String AI1_MODEL_UPDATE_SUCCESS = "更新了 AI1 模型【{{#updateReqVO.name}}】（标识 {{#updateReqVO.model}}，编号 {{#updateReqVO.id}}）";
    String AI1_MODEL_DELETE_SUB_TYPE = "删除 AI1 模型";
    String AI1_MODEL_DELETE_SUCCESS = "删除了 AI1 模型【{{#modelName}}】（编号 {{#id}}）";
    String AI1_MODEL_DELETE_LIST_SUB_TYPE = "批量删除 AI1 模型";
    String AI1_MODEL_DELETE_LIST_SUCCESS = "批量删除了 {{#ids.size()}} 个 AI1 模型，首个编号为 {{#ids[0]}}";

    // ======================= AI1_SKILL_FILE 技能文件 =======================

    String AI1_SKILL_FILE_TYPE = "AI1 技能文件";
    String AI1_SKILL_FILE_CREATE_SUB_TYPE = "创建技能文件";
    String AI1_SKILL_FILE_CREATE_SUCCESS = "创建了技能文件【{{#createReqVO.name}}】（SKILL {{#createReqVO.skillId}}，编号 {{#newId}}）";
    String AI1_SKILL_FILE_RENAME_SUB_TYPE = "重命名技能文件";
    String AI1_SKILL_FILE_RENAME_SUCCESS = "将技能文件【{{#oldName}}】重命名为【{{#renameReqVO.name}}】（编号 {{#renameReqVO.id}}）";
    String AI1_SKILL_FILE_MOVE_SUB_TYPE = "移动技能文件";
    String AI1_SKILL_FILE_MOVE_SUCCESS = "移动了技能文件【{{#skillFileName}}】到目录 {{#moveReqVO.parentId}}（编号 {{#moveReqVO.id}}）";
    String AI1_SKILL_FILE_UPDATE_CONTENT_SUB_TYPE = "保存技能文件内容";
    String AI1_SKILL_FILE_UPDATE_CONTENT_SUCCESS = "保存了技能文件【{{#skillFileName}}】的内容，共 {{#contentLength}} 字符（编号 {{#contentReqVO.id}}）";
    String AI1_SKILL_FILE_DELETE_SUB_TYPE = "删除技能文件";
    String AI1_SKILL_FILE_DELETE_SUCCESS = "删除了技能文件【{{#skillFileName}}】及其后代，共 {{#deletedCount}} 个节点（编号 {{#id}}）";

}
